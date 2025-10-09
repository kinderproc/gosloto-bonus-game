package org.orglot.gosloto.bonus.games.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.gosloto.bonus.games.model.ConsumableEntity;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.ConsumablesRepository;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Сервис покупки сессионных игр (gameSpec = session)
 * Данный тип игр использует consumables - расходные материалы (ресурсы)
 */
@Service
@Slf4j
public class SessionGameBuyService extends DefaultBuyService {

    private final BetJsonParser betJsonParser;
    private final ConsumablesRepository consumablesRepository;

    public SessionGameBuyService(UserSessionService userSessionService,
                                 LogRepository logRepository,
                                 PurchaseService purchaseService,
                                 RewardService rewardService,
                                 PrizeService prizeService,
                                 BonusGameSettingsService bonusGameSettingsService,
                                 List<BonusGameBuyExecuteStrategy> bonusGameTypeBonusGameBuyExecuteStrategyList,
                                 BetJsonParser betJsonParser,
                                 ConsumablesRepository consumablesRepository) {
        super(userSessionService, logRepository, purchaseService, rewardService, prizeService, bonusGameSettingsService,
                bonusGameTypeBonusGameBuyExecuteStrategyList);
        this.betJsonParser = betJsonParser;
        this.consumablesRepository = consumablesRepository;
    }

    /**
     * Покупка бонусной игры, даная реализация обрабатывает и покупку расходников (ресурсов)
     *
     * @param gameBuy     Информация для покупки бонусной игры
     * @param price       Цена (есть в gameBuy, но нужна для обратной совместимости)
     * @param needConsume cписать бонусы да/нет
     * @return Модель с информацией по статусу покупки бонусной игры
     */
    @Override
    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Integer price, boolean needConsume) {
        return Mono.defer(() -> {
            var validate = validateGameBuy(gameBuy);
            if (StringUtils.isNotBlank(validate)) {
                return Mono.just(BonusGameBuyStatus.error(validate));
            }

            Mono<UserSession> sessionMono = retrieveSessionMono(gameBuy);

            return sessionMono.flatMap(oldSession -> {
                if (StringUtils.isNotBlank(gameBuy.getConsumableId())) {
                    // Добавляем в UUID сессии ID расходника, вместо генерации нового UUID. Нужно для разбора логов в САП.
                    var txId = oldSession.getUuid() + "_" + gameBuy.getConsumableId();
                    return consumePoints(gameBuy, price, txId)
                            .thenReturn(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
                }

                return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
            })
            .switchIfEmpty(Mono.defer(() -> {
                if (needConsume) {
                    return consumePointsAndCreateNewSession(gameBuy, price, UUID.randomUUID());
                }

                return createNewSession(null, gameBuy, price, UUID.randomUUID());
            }));
        })
        .flatMap(status -> {
            if (status.getStatus() != PurchaseStatus.SUCCESS) {
                return Mono.just(status);
            }

            return updateConsumables(status, gameBuy);
        })
        .doOnRequest(request -> log.debug("buyGame {}", gameBuy))
        .onErrorResume(e -> {
            log.error("Error when buying game: {}", e.getMessage(), e);
            return Mono.just(new BonusGameBuyStatus(e.getMessage()));
        });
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
            var sid = StringUtils.trimToNull(gameBuy.getSessionId());
            if (sid != null) {
                try {
                    UUID uuid = UUID.fromString(sid);
                    return userSessionService.findByUUID(uuid)
                        .flatMap(session -> List.of(SessionState.START, SessionState.IN_PROGRESS).contains(session.getSessionState()) ? Mono.just(session) :
                            Mono.error(new IllegalStateException("Session '" + sid + "' has wrong state '" + session.getSessionState().name() + "'")))
                        .switchIfEmpty(Mono.defer(() -> {
                            log.error("Session '{}' not found, fallback to search by user/gameType", sid);
                            return Mono.error(new IllegalArgumentException("Session '" + sid + "' not found"));
                        }));
                } catch (IllegalArgumentException ex) {
                    log.warn("Bad sessionId '{}'", sid);
                    return Mono.error(new IllegalArgumentException("Bad sessionId '" + sid + "'"));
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
                    var idStr = StringUtils.trimToEmpty(gameBuy.getConsumableId());
                    if (StringUtils.isBlank(idStr)) {
                        return buildFullList(status, gameBuy.getGameType(), used);
                    }

                    final UUID consumableId;
                    try {
                        consumableId = UUID.fromString(idStr);
                    } catch (Exception e) {
                        log.error("Invalid consumableId: {}", idStr, e);
                        return Mono.error(new IllegalArgumentException("Invalid consumableId: " + idStr));
                    }

                    if (used.stream().anyMatch(c -> consumableId.equals(c.getId()))) {
                        log.warn("Consumable {} already used in session {}", consumableId, sessionUUID);
                        return Mono.error(new IllegalStateException("Consumable " + consumableId + " already used in session " + sessionUUID));
                    }

                    return consumablesRepository.findById(consumableId)
                        .switchIfEmpty(Mono.defer(() -> {
                            log.error("Consumable {} not found", consumableId);
                            return Mono.error(new IllegalArgumentException("Consumable " + consumableId + " not found"));
                        }))
                        .flatMap(entity -> {
                            var updatedUsed = new ArrayList<>(used);
                            updatedUsed.add(toConsumable(entity, false));

                            return persistBet(session, updatedUsed)
                                    .then(buildFullList(status, gameBuy.getGameType(), updatedUsed));
                        });
                })
            )
            .onErrorResume(e -> {
                log.error("Error when updating consumables: {}", e.getMessage(), e);
                return Mono.just(new BonusGameBuyStatus(e.getMessage()));
            });
    }

    private Mono<BonusGameBuyStatus> buildFullList(BonusGameBuyStatus status, String gameType, List<Consumable> used) {
        var usedIds = used.stream().map(Consumable::getId).toList();

        return consumablesRepository.findAllByBonusGameType(gameType)
            .collectList()
            .map(dictionary -> dictionary.stream()
                    .map(entity -> toConsumable(entity, !usedIds.contains(entity.getId())))
                    .toList())
            .map(fullList -> {
                status.setConsumables(fullList);
                return status;
            });
    }

    private Consumable toConsumable(ConsumableEntity e, boolean available) {
        return Consumable.builder()
            .id(e.getId())
            .name(e.getName())
            .price(e.getPrice())
            .weight(e.getWeight())
            .iconUrl(e.getIconUrl())
            .available(available)
            .build();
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
