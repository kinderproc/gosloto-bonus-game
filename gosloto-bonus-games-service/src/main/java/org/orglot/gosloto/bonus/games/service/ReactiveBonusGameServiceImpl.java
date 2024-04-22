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
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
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
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReactiveBonusGameServiceImpl implements ReactiveBonusGameService {
    private static final List<Game> ACTIVE_GAMES = Arrays.stream(Game.values()).filter(Game::isActive).toList();

    private final UsersSessionsRepository usersSessionsRepository;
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
        return Mono.defer(() -> {
            var game = Game.valueOf(gameType);
            UserSession userSession = usersSessionsRepository.findByUserIdAndGameTypeAndSessionStateNot(userId, gameType,
                    List.of(SessionState.COMPLETED.name(), SessionState.EXPIRED.name()));
            if (Objects.isNull(userSession)) {
                return Mono.just(BonusGameConfigOrLastSession.buildWithGameConfig(getGameConfig(game, userId)));
            }
            if (!isUserSessionExpired(userSession)) {
                var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
                var isSupportGame = puzzleGameConfigService.supportedGame(Game.valueOf(gameType));
                var mode = isSupportGame ? null : Integer.parseInt(bet.get(BetDataService.MODE));
                var price = isSupportGame ? null : Integer.parseInt(bet.get(BetDataService.PRICE));
                var scale = isSupportGame ? null : Optional.ofNullable(scalePositionService.findByGameTypeAndPrice(game, price))
                        .map(ScalePosition::getScale)
                        .orElse(Map.of());
                return Mono.just(BonusGameConfigOrLastSession.buildWithSessionUUID(userSession.getUuid(), mode, price, scale));
            }
            usersSessionsRepository.updateSessionState(userSession.getUuid(), SessionState.EXPIRED);
            return Mono.just(BonusGameConfigOrLastSession.buildWithGameConfig(getGameConfig(game, userId)));
        });
    }

    /**
     * Временное решение с хэндлерами далее для всех игр будет возвращаться только ModeTypeGameConfig
     *
     * @param gameType
     * @param userId
     * @return возможные ставки игры
     */
    private AbstractGameConfig getGameConfig(Game gameType, Long userId) {
        var handler = gameConfigHandlers.stream()
                .filter(h -> h.supportedGame(gameType))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Game type is not supported" + gameType));
        return handler.getGameConfig(gameType, userId);
    }

    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
        return Mono.defer(() -> {
            var gameType = gameBuy.getGameType();
            var price = gameBuy.getPrice();

            var validate = validateGameBuy(gameBuy);
            if (StringUtils.isNotBlank(validate)) {
                return Mono.just(BonusGameBuyStatus.error(validate));
            }
            ScalePositionWithPuzzleItem scaleWithItem = null;
            //TODO старая логика
            if (Objects.nonNull(gameBuy.getNominalID())) {
                scaleWithItem = getScaleWithItem(gameBuy);
                if (Objects.isNull(scaleWithItem)) {
                    return Mono.just(BonusGameBuyStatus.error("nominal not found"));
                }
                if (StringUtils.isBlank(scaleWithItem.getPuzzleItemId())) {
                    return Mono.just(BonusGameBuyStatus.error("puzzle item is null"));
                }
                var oldSession =
                        usersSessionsRepository.findByUserIdAndPuzzleId(gameBuy.getUserId(), scaleWithItem.getPuzzleItemId());
                if (Objects.nonNull(oldSession)) {
                    return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
                }
                price = scaleWithItem.getPrice();
            } else {
                var oldSession = usersSessionsRepository.findByUserIdAndGameTypeAndSessionState(gameBuy.getUserId(),
                        gameType, SessionState.START.name());
                if (Objects.nonNull(oldSession)) {
                    return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
                }
            }

            var newUUID = UUID.randomUUID();
            var consumePointsResponse = purchaseService.consumePoints(gameBuy.getMobile(),
                    Game.valueOf(gameType), price, newUUID);

            if (Objects.nonNull(consumePointsResponse) && Objects.isNull(consumePointsResponse.getCode()) &&
                    Objects.isNull(consumePointsResponse.getMessage())) {
                //TODO вынести в общую схему логики BetData
                var bet = BetDataService.toJsonBetData(gameBuy.getMode(), price);

                var uuid = userSessionService.createUserSession(newUUID, gameType, gameBuy.getUserId(), bet,
                        null, consumePointsResponse.getSapTransactionId(),
                        Objects.nonNull(scaleWithItem) ? scaleWithItem.getNominalID() : null,
                        Objects.nonNull(scaleWithItem) ? scaleWithItem.getPuzzleItemId() : null);
                logRepository.log(new NewBonusGameSessionMessage(gameType, price, null,
                        NewBonusGameSessionMessage.SessionState.CREATE));
                return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid));
            }
            return Mono.just(BonusGameBuyStatus.error(Objects.nonNull(consumePointsResponse) ? consumePointsResponse.getMessage() : null));
        });
    }

    @Deprecated
    public Mono<BonusGameBuyStatus> buyStatus(UUID sessionUUID, Long userId) {
        return Mono.defer(() -> {
            UserSession userSession = userSessionService.findByUUIDAndUserId(sessionUUID, userId);
            if (Objects.nonNull(userSession)) {
                return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, userSession.getUuid()));
            }
            log.error("buyStatus: bad session {}", userSession);
            return Mono.just(BonusGameBuyStatus.error("session not found"));
        });
    }

    public Mono<BonusGamePlayStatus> play(@NonNull UUID sessionUUID, @NonNull Long userId) {
        return Mono.defer(() -> {
            UserSession session = usersSessionsRepository.findByUUIDAndUserId(sessionUUID, userId);
            if (Objects.isNull(session)) {
                return Mono.just(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "session not found"));
            }
            var game = Game.valueOf(session.getGameType());
            var handler = bonusGameProcessHandlers.stream()
                    .filter(h -> h.supportedGame(game))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
            return Mono.just(handler.play(session));
        });
    }

    public Mono<BonusGamePlayStatus> playStatus(@NonNull UUID sessionUUID, @NonNull Long userId) {
        return Mono.defer(() -> {
            UserSession session = usersSessionsRepository.findByUUIDAndUserId(sessionUUID, userId);
            if (Objects.isNull(session)) {
                return Mono.just(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "session not found"));
            }
            var game = Game.valueOf(session.getGameType());
            var handler = bonusGameProcessHandlers.stream()
                    .filter(h -> h.supportedGame(game))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
            return Mono.just(handler.playStatus(session));
        });
    }

    public Mono<GameCompleteResult> completeBonusGame(@NonNull UUID sessionUUID, @NonNull Long userId, Boolean isWin, String mobile) {
        return Mono.defer(() -> {
            log.info("endBonusGame: sessionUUID={}, userId={}", sessionUUID, userId);
            UserSession session = usersSessionsRepository.findByUUIDAndUserId(sessionUUID, userId);
            if (Objects.isNull(session)) {
                return Mono.empty();
            }
            var game = Game.valueOf(session.getGameType());
            var handler = bonusGameProcessHandlers.stream()
                    .filter(h -> h.supportedGame(game))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Game type is not supported" + game));
            return Mono.just(handler.endBonusGame(session, isWin, mobile));
        });
    }

    @Deprecated
    public Mono<BonusGameTransferStatus> transferStatus(UUID uuid, Long userId) {
        return Mono.defer(() -> {
            UserSession session = usersSessionsRepository.findByUUID(uuid);
            if (Objects.isNull(session)) {
                return Mono.just(new BonusGameTransferStatus(PurchaseStatus.ERROR, "session not found"));
            }
            if (!session.getUserId().equals(userId)) {
                return Mono.just(new BonusGameTransferStatus(PurchaseStatus.ERROR, "user"));
            }

            return Mono.just(new BonusGameTransferStatus(PurchaseStatus.SUCCESS));
        });
    }

    private ScalePositionWithPuzzleItem getScaleWithItem(BonusGameBuy gameBuy) {
        var cachedNominal =
                userPuzzleItemRedisRepository.get(gameBuy.getUserId(), Game.valueOf(gameBuy.getGameType()));
        if (Objects.nonNull(cachedNominal)) {
            return cachedNominal.stream()
                    .filter(sp -> sp.getNominalID().equals(gameBuy.getNominalID()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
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

    private boolean isUserSessionExpired(@NonNull UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant().atZone(ZoneId.systemDefault()))
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

}
