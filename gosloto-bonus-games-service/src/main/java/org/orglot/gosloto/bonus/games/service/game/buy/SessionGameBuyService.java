package org.orglot.gosloto.bonus.games.service.game.buy;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.gosloto.bonus.games.model.ConsumableEntity;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BetJsonParser;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.ConsumablesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Сервис покупки сессионных игр (gameSpec = session)
 * Данный тип игр использует consumables - расходные материалы (ресурсы)
 */
@Service
@Slf4j
public class SessionGameBuyService extends DefaultBuyService {

    private final BetJsonParser betJsonParser;
    private final ConsumablesService consumablesService;

    public SessionGameBuyService(UserSessionService userSessionService,
                                 LogRepository logRepository,
                                 PurchaseService purchaseService,
                                 RewardService rewardService,
                                 PrizeService prizeService,
                                 BonusGameSettingsService bonusGameSettingsService,
                                 List<BonusGameBuyExecuteStrategy> bonusGameTypeBonusGameBuyExecuteStrategyList,
                                 BetJsonParser betJsonParser,
                                 ConsumablesService consumablesService,
                                 UserPuzzleCollectionService userPuzzleCollectionService) {
        super(userSessionService, logRepository, purchaseService, rewardService, prizeService, bonusGameSettingsService,
                bonusGameTypeBonusGameBuyExecuteStrategyList, userPuzzleCollectionService);
        this.betJsonParser = betJsonParser;
        this.consumablesService = consumablesService;
    }

    /**
     * Покупка бонусной игры, даная реализация обрабатывает и покупку расходников (ресурсов)
     *
     * @param gameBuy     Информация для покупки бонусной игры
     * @param inputPrice  Цена (есть в gameBuy, но нужна для обратной совместимости)
     * @param needConsume cписать бонусы да/нет
     * @return Модель с информацией по статусу покупки бонусной игры
     */
    @Override
    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Double inputPrice, boolean needConsume) {
        return Mono.defer(() -> {
            var validate = validateGameBuy(gameBuy);
            if (StringUtils.isNotBlank(validate)) {
                return Mono.just(BonusGameBuyStatus.error(validate));
            }

            return StringUtils.isNotBlank(gameBuy.getConsumableUUID()) ?
                buyWithConsumablePrice(gameBuy, needConsume) :
                buyWithInputPrice(gameBuy, inputPrice, needConsume);
        })
        .flatMap(status -> status.getStatus() != PurchaseStatus.SUCCESS ?
            Mono.just(status) :
            updateConsumables(status, gameBuy))
        .doOnRequest(request -> log.debug("buyGame {}", gameBuy))
        .onErrorResume(e -> {
            log.error("Error when buying game: {}", e.getMessage(), e);
            return Mono.just(new BonusGameBuyStatus(e.getMessage()));
        });
    }

    private Mono<BonusGameBuyStatus> buyWithInputPrice(BonusGameBuy gameBuy, Double inputPrice, boolean needConsume) {
        var priceMono = Mono.just(inputPrice);
        Mono<UserSession> sessionMono = retrieveSessionMono(gameBuy);
        return priceMono.flatMap(price ->
                sessionMono.flatMap(oldSession -> Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid())))
                        .switchIfEmpty(Mono.defer(() -> needConsume ?
                                consumePointsAndCreateNewSession(gameBuy, price, UUID.randomUUID()) :
                                createNewSession(null, gameBuy, price.intValue(), UUID.randomUUID())
                        ))
        );
    }

    private Mono<BonusGameBuyStatus> buyWithConsumablePrice(BonusGameBuy gameBuy, boolean needConsume) {
        var priceMono = getConsumablePrice(gameBuy.getConsumableUUID())
            .doOnError(e -> log.error("Can't receive consumable price for consumable {}: {}",
                gameBuy.getConsumableUUID(), e.getMessage(), e))
            .onErrorMap(e -> new RuntimeException(String.format("Can't receive consumable price for consumable %s: %s",
                gameBuy.getConsumableUUID(), e.getMessage())));
        Mono<UserSession> sessionMono = retrieveSessionMono(gameBuy);

        return priceMono.flatMap(price ->
                sessionMono.flatMap(oldSession -> {
                            // Добавляем в UUID сессии ID расходника, вместо генерации нового UUID. Нужно для разбора логов в САП.
                            var txId = oldSession.getUuid() + "_" + gameBuy.getConsumableUUID();
                            return consumePoints(gameBuy, Double.valueOf(price * 100).longValue(), txId)
                                    .map(resp -> {
                                        if (resp.getSapTransactionId() == null && resp.getExternalTransactionId() == null &&
                                                resp.getConsumedPoints() == null) {
                                            var msg = resp.getMessage();
                                            return new BonusGameBuyStatus(msg == null ? "Undefined exception" : msg);
                                        }
                                        return new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid());
                                    });
                        })
                        .switchIfEmpty(Mono.defer(() -> needConsume ?
                                consumePointsAndCreateNewSession(gameBuy, price, UUID.randomUUID()) :
                                createNewSession(null, gameBuy, price.intValue(), UUID.randomUUID())
                        ))
        );
    }

    private Mono<Double> getConsumablePrice(String consumableUUID) {
        return Mono.fromCallable(() -> UUID.fromString(consumableUUID))
                .flatMap(consumablesService::findById)
                .map(ConsumableEntity::getPrice)
                .map(Long::doubleValue);

    }

    @Override
    protected String validateGameBuy(BonusGameBuy gameBuy) {
        if (Objects.isNull(gameBuy.getGameType())) {
            return "game type required";
        }
        if (Objects.isNull(gameBuy.getMobile())) {
            return "mobile required";
        }
        if (Objects.isNull(gameBuy.getMode()) || Objects.isNull(gameBuy.getPrice())) {
            return "mode required";
        }
        var gameModes = bonusGameSettingsService.getModes(BonusGameType.valueOf(gameBuy.getGameType())).stream()
                .map(Mode::getNumber).toList();
        if (!gameModes.contains(gameBuy.getMode())) {
            return "mode not found";
        }
        if (Objects.isNull(gameBuy.getUserId())) {
            return "user required";
        }
        return null;
    }

    /**
     * Возвращает Mono сессии, для последующей обработки.
     * ID сессии корректен и она есть в базе - ищем по ID.
     * ID сессии не корректен/сессии нет в БД - бросаем исключение.
     * ID сессии не указан - ищем по ID пользователя, типу игры и статусу
     *
     * @param gameBuy Информация для покупки бонусной игры
     * @return Mono сессии
     */
    private Mono<UserSession> retrieveSessionMono(BonusGameBuy gameBuy) {
        return Mono.defer(() -> {
            var sid = StringUtils.trimToNull(gameBuy.getSessionUUID());
            if (sid != null) {
                try {
                    UUID uuid = UUID.fromString(sid);
                    return userSessionService.findByUUID(uuid)
                        .flatMap(session -> List.of(SessionState.START, SessionState.IN_PROGRESS)
                            .contains(session.getSessionState()) ?
                                Mono.just(session) :
                                Mono.error(new IllegalStateException("Session '" + sid + "' has wrong state '" +
                                    session.getSessionState().name() + "'"))
                        )
                        .switchIfEmpty(Mono.defer(() -> {
                            log.error("Session '{}' not found, fallback to search by user/gameType", sid);
                            return Mono.error(new IllegalArgumentException("Session '" + sid + "' not found"));
                        }));
                } catch (IllegalArgumentException ex) {
                    log.warn("Bad sessionUUID '{}'", sid);
                    return Mono.error(new IllegalArgumentException("Bad sessionUUID '" + sid + "'"));
                }
            }

            return userSessionService.findByUserIdAndGameTypeAndSessionState(
                gameBuy.getUserId(),
                BonusGameType.valueOf(gameBuy.getGameType()),
                List.of(SessionState.START, SessionState.IN_PROGRESS));
        });
    }

    /**
     * Обновляет состояние расподников в БД
     *
     * @param status  Модель с информацией по статусу покупки бонусной игры
     * @param gameBuy Информация для покупки бонусной игры
     * @return список расходников с флагом доступности для покупки
     */
    private Mono<BonusGameBuyStatus> updateConsumables(BonusGameBuyStatus status, BonusGameBuy gameBuy) {
        // Обязательно берем ID сессии из статуса, т.к. в gameBuy он мог отсутствовать
        var sessionUUID = status.getSessionUUID();

        return userSessionService.findByUUID(sessionUUID)
            .switchIfEmpty(Mono.defer(() -> Mono.error(new IllegalArgumentException("Session '" + sessionUUID + "' not found"))))
            .flatMap(session -> betJsonParser.parseConsumablesOrEmptyReactive(session.getBet())
                .flatMap(used -> {
                    var idStr = StringUtils.trimToEmpty(gameBuy.getConsumableUUID());
                    if (StringUtils.isBlank(idStr)) {
                        return consumablesService.fillAllConsumables(status, gameBuy.getGameType(), used);
                    }

                    final UUID consumableUUID;
                    try {
                        consumableUUID = UUID.fromString(idStr);
                    } catch (Exception e) {
                        log.error("Invalid consumableUUID: {}", idStr, e);
                        return Mono.error(new IllegalArgumentException("Invalid consumableUUID: " + idStr));
                    }

                    if (used.stream().anyMatch(c -> consumableUUID.equals(c.getId()))) {
                        log.warn("Consumable {} already used in session {}", consumableUUID, sessionUUID);
                        return Mono.error(new IllegalStateException("Consumable " + consumableUUID +
                                " already used in session " + sessionUUID));
                    }

                    return consumablesService.findById(consumableUUID)
                        .switchIfEmpty(Mono.defer(() -> {
                            log.error("Consumable {} not found", consumableUUID);
                            return Mono.error(new IllegalArgumentException("Consumable " + consumableUUID + " not found"));
                        }))
                        .flatMap(entity -> {
                            var updatedUsed = new ArrayList<>(used);
                            updatedUsed.add(consumablesService.toConsumable(entity, false));

                            return persistBet(session, updatedUsed)
                                    .then(consumablesService.fillAllConsumables(status, gameBuy.getGameType(), updatedUsed));
                        });
                })
            )
            .onErrorResume(e -> {
                log.error("Error when updating consumables: {}", e.getMessage(), e);
                return Mono.just(new BonusGameBuyStatus(e.getMessage()));
            });
    }

    private Mono<Void> persistBet(UserSession session, List<Consumable> consumables) {
        var bet = session.getBet();
        var json = BetDataService.toSessionJsonBetData(
                betJsonParser.parseIntegerOrEmpty(bet, "mode"),
                betJsonParser.parseIntegerOrEmpty(bet, "price"),
                betJsonParser.parseIntegerOrEmpty(bet, "indexPrice"),
                consumables);

        return userSessionService.updateBet(session.getUuid(), json)
                .then();
    }
}
