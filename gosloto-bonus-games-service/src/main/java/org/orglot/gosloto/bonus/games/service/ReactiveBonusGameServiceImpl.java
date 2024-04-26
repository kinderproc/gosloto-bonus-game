package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameConfigOrLastSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.service.configs.GameConfigHandler;
import org.orglot.gosloto.bonus.games.service.configs.impl.PuzzleGameConfigService;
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
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.validation.constraints.NotNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReactiveBonusGameServiceImpl implements ReactiveBonusGameService {
    private static final List<Game> ACTIVE_GAMES = Arrays.stream(Game.values()).filter(Game::isActive).toList();

    private final UserSessionService userSessionService;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final LogRepository logRepository;
    private final PurchaseService purchaseService;
    private final List<GameConfigHandler> gameConfigHandlers;
    private final List<BonusGameProcessHandler> bonusGameProcessHandlers;
    private final PuzzleGameConfigService puzzleGameConfigService;
    private final ScalePositionService scalePositionService;

    @Deprecated
    public Flux<String> getAvailableBonusGames() {
        return Flux.fromIterable(ACTIVE_GAMES).map(Enum::name);
    }

    public Flux<Game> getActiveBonusGames() {
        return Flux.fromIterable(ACTIVE_GAMES);
    }

    /**
     * Получение активной сессии пользователя по типу игры,
     * в случае ее отсутствия - всех возможных ставок игры (режимов, доступных пазлов и т.п.)
     *
     * @param gameType - название игры
     * @param userId   - идентификатор пользователя
     * @return UUID активной сессии или возможные ставки игры
     */
    public Mono<BonusGameConfigOrLastSession> getBonusGameConfigOrSessionUUID(@NonNull String gameType, long userId) {
        return userSessionService.findByUserIdAndGameTypeAndSessionStateNot(userId, Game.valueOf(gameType),
                        List.of(SessionState.COMPLETED, SessionState.EXPIRED))
                .flatMap(userSession -> {
                    if (isUserSessionExpired(userSession)) {
                        return processExpiredUserSession(userSession.getUuid(),
                                Game.valueOf(userSession.getGameType()),
                                userSession.getUserId());
                    }
                    return processExistAndNotExpiredUserSession(userSession);
                })
                .switchIfEmpty(Mono.defer(() -> buildWithGameConfig(gameType, userId)))
                .doOnError(error -> log.error("Error when getBonusGameConfigOrSessionUUID: {}", error.getMessage()));
    }

    private Mono<BonusGameConfigOrLastSession> buildWithGameConfig(String gameType, Long userId) {
        return getGameConfig(Game.valueOf(gameType), userId).map(BonusGameConfigOrLastSession::buildWithGameConfig);
    }

    private Mono<BonusGameConfigOrLastSession> processExpiredUserSession(UUID uuid, Game game, Long userId) {
        return userSessionService.updateState(uuid, SessionState.EXPIRED)
                .then(buildWithGameConfig(game.name(), userId));
    }

    private Mono<BonusGameConfigOrLastSession> processExistAndNotExpiredUserSession(UserSession userSession) {
        if (puzzleGameConfigService.supportedGame(Game.valueOf(userSession.getGameType()))) {
            return Mono.just(BonusGameConfigOrLastSession.buildWithSessionUUID(userSession.getUuid(), null, null, null));
        } else {
            var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
            var mode = Integer.parseInt(bet.get(BetDataService.MODE));
            var price = Integer.parseInt(bet.get(BetDataService.PRICE));
            return getScale(userSession.getGameType(), price)
                    .map(scale -> BonusGameConfigOrLastSession.buildWithSessionUUID(userSession.getUuid(), mode, price, scale));
        }
    }

    private Mono<Map<String, String>> getScale(String gameType, Integer price) {
        return scalePositionService.findByGameTypeAndPrice(Game.valueOf(gameType), price)
                .map(ScalePosition::getScale)
                .defaultIfEmpty(Map.of())
                .doOnError(error -> log.error("Error when getScale: {}", error.getMessage()));
    }

    /**
     * Временное решение с хэндлерами далее для всех игр будет возвращаться только ModeTypeGameConfig
     *
     * @param gameType
     * @param userId
     * @return возможные ставки игры
     */
    private Mono<AbstractGameConfig> getGameConfig(Game gameType, Long userId) {
        return Mono.just(gameConfigHandlers)
                .map(gameConfigHandlers -> gameConfigHandlers.stream()
                        .filter(handler -> handler.supportedGame(gameType))
                        .findFirst()
                        .orElseThrow(() -> new RuntimeException("Game type is not supported" + gameType)))
                .flatMap(handler -> handler.getGameConfig(gameType, userId));
    }

    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
        return Mono.defer(() -> {
                    var validate = validateGameBuy(gameBuy);
                    if (StringUtils.isNotBlank(validate)) {
                        return Mono.just(BonusGameBuyStatus.error(validate));
                    }

                    //TODO старая логика
                    if (Objects.nonNull(gameBuy.getNominalID())) {
                        return getScaleWithItem(gameBuy)
                                .flatMap(scalePositionWithPuzzleItem -> {
                                    if (StringUtils.isBlank(scalePositionWithPuzzleItem.getPuzzleItemId())) {
                                        return Mono.just(BonusGameBuyStatus.error("puzzle item is null"));
                                    }
                                    return userSessionService.findByUserIdAndPuzzleId(gameBuy.getUserId(),
                                                    scalePositionWithPuzzleItem.getPuzzleItemId())
                                            .map(oldSession -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()))
                                            .switchIfEmpty(Mono.defer(() -> consumePointsAndCreateNewSession(gameBuy,
                                                    scalePositionWithPuzzleItem.getPrice(),
                                                    scalePositionWithPuzzleItem.getNominalID(),
                                                    scalePositionWithPuzzleItem.getPuzzleItemId())))
                                            .doOnError(error -> log.error("Error when buyGame puzzle: {}",
                                                    error.getMessage()));

                                })
                                .defaultIfEmpty(BonusGameBuyStatus.error("nominal not found"))
                                .doOnError(error -> log.error("Error when buyGame puzzle: {}", error.getMessage()));
                    } else {
                        return userSessionService.findByUserIdAndGameTypeAndSessionState(gameBuy.getUserId(),
                                        Game.valueOf(gameBuy.getGameType()), SessionState.START)
                                .map(oldSession -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()))
                                .switchIfEmpty(Mono.defer(() -> consumePointsAndCreateNewSession(gameBuy, gameBuy.getPrice(), null, null)))
                                .doOnError(error -> log.error("Error when buyGame: {}", error.getMessage()));
                    }
                })
                .doOnRequest(request -> log.debug("buyGame {}", gameBuy));
    }

    public Mono<BonusGameBuyStatus> consumePointsAndCreateNewSession(BonusGameBuy gameBuy,
                                                                     @NotNull Integer price,
                                                                     Long nominalID,
                                                                     String puzzleItemId) {
        var newUUID = UUID.randomUUID();
        return Mono.fromCallable(() ->
                        purchaseService.consumePoints(gameBuy.getMobile(), Game.valueOf(gameBuy.getGameType()), price, newUUID))
                .flatMap(consumePointsResponse -> {
                    if (Objects.isNull(consumePointsResponse.getCode()) && Objects.isNull(consumePointsResponse.getMessage())) {
                        //TODO вынести в общую схему логики BetData
                        var bet = BetDataService.toJsonBetData(gameBuy.getMode(), price);

                        return userSessionService.createUserSession(newUUID, gameBuy.getGameType(), gameBuy.getUserId(), bet, null,
                                        consumePointsResponse.getSapTransactionId(), nominalID, puzzleItemId)
                                .map(uuid -> {
                                    logRepository.log(new NewBonusGameSessionMessage(gameBuy.getGameType(), price, null,
                                            NewBonusGameSessionMessage.SessionState.CREATE));
                                    return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid);
                                });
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

    public Mono<BonusGamePlayStatus> play(@NonNull UUID sessionUUID, @NonNull Long userId) {
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .doOnRequest(req -> log.info("sessionUUID {}, userId {}", sessionUUID, userId))
                .flatMap(userSession -> {
                    var game = Game.valueOf(userSession.getGameType());
                    var handler = bonusGameProcessHandlers.stream()
                            .filter(h -> h.supportedGame(game))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
                    return handler.play(userSession);
                })
                .defaultIfEmpty(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "session not found"))
                .doOnError(error -> log.error("Error when play: {}", error.getMessage()));
    }

    public Mono<BonusGamePlayStatus> playStatus(@NonNull UUID sessionUUID, @NonNull Long userId) {
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .flatMap(userSession -> {
                    var game = Game.valueOf(userSession.getGameType());
                    var handler = bonusGameProcessHandlers.stream()
                            .filter(h -> h.supportedGame(game))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
                    return handler.playStatus(userSession);
                })
                .defaultIfEmpty(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "session not found"))
                .doOnError(error -> log.error("Error when playStatus: {}", error.getMessage()));
    }

    public Mono<GameCompleteResult> completeBonusGame(@NonNull UUID sessionUUID, @NonNull Long userId, Boolean isWin, String mobile) {
        log.debug("completeBonusGame: sessionUUID={}, userId={}, isWin={}", sessionUUID, userId, isWin);
        return userSessionService.findByUUIDAndUserId(sessionUUID, userId)
                .flatMap(userSession -> {
                    var game = Game.valueOf(userSession.getGameType());
                    var handler = bonusGameProcessHandlers.stream()
                            .filter(h -> h.supportedGame(game))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
                    return handler.completeBonusGame(userSession, isWin, mobile);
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

    private Mono<ScalePositionWithPuzzleItem> getScaleWithItem(BonusGameBuy gameBuy) {
        return userPuzzleItemRedisRepository.get(gameBuy.getUserId(), Game.valueOf(gameBuy.getGameType()))
                .flatMap(scalePositionWithPuzzleItemList -> Mono.justOrEmpty(scalePositionWithPuzzleItemList.stream()
                        .filter(sp -> sp.getNominalID().equals(gameBuy.getNominalID()))
                        .findFirst()));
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
