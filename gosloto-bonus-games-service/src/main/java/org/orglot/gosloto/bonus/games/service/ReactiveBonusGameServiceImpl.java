package org.orglot.gosloto.bonus.games.service;

import com.google.protobuf.NullValue;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameConfigOrLastSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.gosloto.bonus.games.grpc.GameTypeResponseGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.NullableString;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.validation.constraints.NotNull;

import static org.orglot.gosloto.bonus.games.service.PrizeService.NO_WIN;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReactiveBonusGameServiceImpl implements ReactiveBonusGameService {
    private static final List<BonusGameType> AVAILABLE_GAMES = Arrays.stream(BonusGameType.values()).toList();

    private final UserSessionService userSessionService;
    private final LogRepository logRepository;
    private final PurchaseService purchaseService;
    private final ModeGameConfigService modeGameConfigService;
    private final List<BonusGameProcessHandler> bonusGameProcessHandlers;
    private final PrizeService prizeService;
    private final BonusGameSettingsService bonusGameSettingsService;

    public Flux<GameTypeResponseGrpc> getAvailableBonusGames() {
        return Flux.fromIterable(AVAILABLE_GAMES)
            .map(gameType -> {
              var gameConfig = bonusGameSettingsService.getByGameType(gameType.name());
              return GameTypeResponseGrpc.newBuilder()
                .setGameType(gameType.name())
                .setVisible(gameConfig.isVisible())
                .setSmallIcon(Objects.isNull(gameConfig.getGraphic()) || Objects.isNull(gameConfig.getGraphic().getSmallIcon()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getGraphic().getSmallIcon()).build())
                .setBigIcon(Objects.isNull(gameConfig.getGraphic()) || Objects.isNull(gameConfig.getGraphic().getBigIcon()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getGraphic().getBigIcon()).build())
                .setSmallHover(Objects.isNull(gameConfig.getGraphic()) || Objects.isNull(gameConfig.getGraphic().getSmallHover()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getGraphic().getSmallHover()).build())
                .setGameUrl(Objects.isNull(gameConfig.getGameUrl()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getGameUrl()).build())
                .setMpIcon(Objects.isNull(gameConfig.getGraphic()) || Objects.isNull(gameConfig.getGraphic().getMpIcon()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getGraphic().getMpIcon()).build())
                .setTitle(Objects.isNull(gameConfig.getTitle()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getTitle()).build())
                .setRules(Objects.isNull(gameConfig.getRules()) ?
                    NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                    NullableString.newBuilder().setValue(gameConfig.getRules()).build())
                .setOrder(gameConfig.getOrder())
                .build();
            })
            .doOnError(e -> log.error("Error when get config for bonus game. Error {}", e.getMessage()))
            .onErrorContinue((e, i) -> Mono.empty());
    }

    /**
     * Получение активной сессии пользователя по типу игры,
     * в случае ее отсутствия - всех возможных ставок игры (режимов, доступных пазлов и т.п.)
     *
     * @param gameType - название игры
     * @param userId   - идентификатор пользователя
     * @return UUID активной сессии или возможные ставки игры
     */
    public Mono<BonusGameConfigOrLastSession> getBonusGameConfigOrSessionUUID(@NonNull String gameType, Long userId) {
        return userSessionService.findByUserIdAndGameTypeAndSessionStateNot(userId, BonusGameType.valueOf(gameType),
                        List.of(SessionState.COMPLETED, SessionState.EXPIRED))
                .flatMap(userSession -> {
                    if (isUserSessionExpired(userSession)) {
                        return processExpiredUserSession(userSession.getUuid(),
                                BonusGameType.valueOf(userSession.getGameType()));
                    }
                    return processExistAndNotExpiredUserSession(userSession);
                })
                .switchIfEmpty(Mono.defer(() -> buildWithGameConfig(gameType)))
                .doOnError(error -> log.error("Error when getBonusGameConfigOrSessionUUID: {}", error.getMessage()));
    }

    private Mono<BonusGameConfigOrLastSession> buildWithGameConfig(String gameType) {
        return modeGameConfigService.getGameConfig(BonusGameType.valueOf(gameType)).map(BonusGameConfigOrLastSession::buildWithGameConfig);
    }

    private Mono<BonusGameConfigOrLastSession> processExpiredUserSession(UUID uuid, BonusGameType game) {
        return userSessionService.updateState(uuid, SessionState.EXPIRED)
                .then(buildWithGameConfig(game.name()));
    }

    private Mono<BonusGameConfigOrLastSession> processExistAndNotExpiredUserSession(UserSession userSession) {
        var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
        var mode = Integer.parseInt(bet.get(BetDataService.MODE));
        var price = Integer.parseInt(bet.get(BetDataService.PRICE));
        var scale = bonusGameSettingsService.getScale(userSession.getGameType(), price);
        return Mono.just(BonusGameConfigOrLastSession.buildWithSessionUUID(userSession.getUuid(), mode, price, scale,
                userSession.getPrize()));
    }

    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
        return Mono.defer(() -> {
                    var validate = validateGameBuy(gameBuy);
                    if (StringUtils.isNotBlank(validate)) {
                        return Mono.just(BonusGameBuyStatus.error(validate));
                    }
                    return userSessionService.findByUserIdAndGameTypeAndSessionState(gameBuy.getUserId(),
                                    BonusGameType.valueOf(gameBuy.getGameType()), SessionState.START)
                            .map(oldSession -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()))
                            .switchIfEmpty(Mono.defer(() -> consumePointsAndCreateNewSession(gameBuy, gameBuy.getPrice(), null)))
                            .doOnError(error -> log.error("Error when buyGame: {}", error.getMessage()));
                })
                .doOnRequest(request -> log.debug("buyGame {}", gameBuy));
    }

    public Mono<BonusGameBuyStatus> consumePointsAndCreateNewSession(BonusGameBuy gameBuy,
                                                                     @NotNull Integer price,
                                                                     Integer puzzleItemId) {
        var newUUID = UUID.randomUUID();
        return Mono.fromCallable(() ->
                        purchaseService.consumePoints(gameBuy.getMobile(), BonusGameType.valueOf(gameBuy.getGameType()), price, newUUID))
                .flatMap(consumePointsResponse -> {
                    if (Objects.isNull(consumePointsResponse.getCode()) && Objects.isNull(consumePointsResponse.getMessage())) {
                        //TODO вынести в общую схему логики BetData
                        var bet = BetDataService.toJsonBetData(gameBuy.getMode(), price,
                                bonusGameSettingsService.getPriceIndex(BonusGameType.valueOf(gameBuy.getGameType()), price));
                        var prize = prizeService.getPrize(BonusGameType.valueOf(gameBuy.getGameType()), gameBuy.getMode(), price);
                        return userSessionService.createUserSession(newUUID, gameBuy.getGameType(), gameBuy.getUserId(), bet, null,
                                        consumePointsResponse.getSapTransactionId(), puzzleItemId, prize)
                                .map(uuid -> {
                                    logRepository.log(new NewBonusGameSessionMessage(gameBuy.getGameType(), price, prize.stream()
                                            .mapToInt(Integer::intValue).sum(), NewBonusGameSessionMessage.SessionState.CREATE));
                                    return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid);
                                })
                            .defaultIfEmpty(BonusGameBuyStatus.error("Error when create user session"));
                    } else {
                        return Mono.just(BonusGameBuyStatus.error(consumePointsResponse.getMessage()));
                    }
                })
                .defaultIfEmpty(BonusGameBuyStatus.error(null))
                .doOnError(error -> log.error("Error when consumePointsAndCreateNewSession: {}", error.getMessage()));
    }

    @Deprecated
    public Mono<BonusGameBuyStatus> buyStatus(UUID sessionUUID, Long userId) {
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .map(userSession -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, userSession.getUuid()))
                .defaultIfEmpty(BonusGameBuyStatus.error("session not found"))
                .doOnError(error -> log.error("Error when buyStatus: {}", error.getMessage()));
    }

    private Mono<BonusGamePlayStatus> play(UserSession session) {
        return switch (session.getSessionState()) {
            case COMPLETED -> Mono.just(new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, session.getUuid()));
            case EXPIRED -> Mono.just(new BonusGamePlayStatus(PlayStatusResponse.ERROR, session.getUuid()));
            case IN_PROGRESS -> Mono.just(new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, session.getPrize(), session.getUuid()));
            default -> userSessionService.playUserSession(session.getUuid())
                    .thenReturn(new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, session.getPrize(), session.getUuid()));
        };
    }

    public Mono<BonusGamePlayStatus> play(@NonNull UUID sessionUUID, @NonNull Long userId, Integer modeNumber) {
        log.debug("playBonusGame: sessionUUID={}, userId={}", sessionUUID, userId);
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .flatMap(userSession -> {
                    var game = BonusGameType.valueOf(userSession.getGameType());
                    var handler = bonusGameProcessHandlers.stream()
                            .filter(h -> h.supportedGame(game))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
                    return handler.play(userSession, modeNumber);
                })
                .defaultIfEmpty(BonusGamePlayStatus.error("session not found"))
                .doOnError(error -> log.error("Error when playBonusGame: {}", error.getMessage()));
    }

    public Mono<BonusGamePlayStatus> playStatus(@NonNull UUID sessionUUID, @NonNull Long userId) {
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .flatMap(this::play)
                .defaultIfEmpty(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "session not found"));
    }

    public Mono<GameCompleteResult> completeBonusGame(@NonNull UUID sessionUUID,
                                                      @NonNull Long userId,
                                                      Boolean isWin,
                                                      int score,
                                                      int avscore,
                                                      String mobile) {
        log.debug("completeBonusGame: sessionUUID={}, userId={}, isWin={}", sessionUUID, userId, isWin);
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .flatMap(userSession -> {
                    var game = BonusGameType.valueOf(userSession.getGameType());
                    if (Objects.isNull(userSession.getPrize())) {
                        log.warn("Prize is null for session uuid {}, set no win", sessionUUID);
                        userSession.setPrize(List.of(NO_WIN));
                    }
                    var handler = bonusGameProcessHandlers.stream()
                            .filter(h -> h.supportedGame(game))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
                    return handler.completeBonusGame(userSession, isWin, score, avscore, mobile);
                })
                .defaultIfEmpty(GameCompleteResult.error("session not found"))
                .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
    }

    @Deprecated
    public Mono<BonusGameTransferStatus> transferStatus(UUID uuid, Long userId) {
        return userSessionService.findByUUID(uuid)
                .map(userSession -> {
                    if (!userSession.getUserId().equals(userId)) {
                        return new BonusGameTransferStatus(PurchaseStatus.ERROR, "user");
                    }
                    return new BonusGameTransferStatus(PurchaseStatus.SUCCESS);
                })
                .defaultIfEmpty(new BonusGameTransferStatus(PurchaseStatus.ERROR, "session not found"))
                .doOnError(error -> log.error("Error when transferStatus: {}", error.getMessage()));
    }

    private String validateGameBuy(BonusGameBuy gameBuy) {
        if (Objects.isNull(gameBuy.getGameType())) {
            return "game type required";
        }
        if (Objects.isNull(gameBuy.getMobile())) {
            return "mobile required";
        }
        if (Objects.isNull(gameBuy.getNominalID()) && (Objects.isNull(gameBuy.getMode()) || Objects.isNull(gameBuy.getPrice()))) {
            return "mode required";
        }
        var gameModes = bonusGameSettingsService.getModes(BonusGameType.valueOf(gameBuy.getGameType())).stream()
                .map(Mode::getNumber).toList();
        var gamePrice = bonusGameSettingsService.getModes(BonusGameType.valueOf(gameBuy.getGameType())).stream()
                .filter(mode -> mode.getNumber().equals(gameBuy.getMode()))
                .map(Mode::getPrice).toList();
        if (!gameModes.contains(gameBuy.getMode())) {
            return "mode not found";
        }
        if (!gamePrice.contains(gameBuy.getPrice())) {
            return "price not found";
        }
        if (Objects.isNull(gameBuy.getUserId())) {
            return "user required";
        }
        return null;
    }

    private Boolean isUserSessionExpired(UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant().atZone(ZoneId.systemDefault()))
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

}
