package org.orglot.gosloto.bonus.games.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.bonus.games.model.response.PurchaseStatus;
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

    @Override
    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Integer calculatedPrice, boolean needConsume) {
        return Mono.defer(() -> {
            var validate = validateGameBuy(gameBuy);

            if (StringUtils.isNotBlank(validate)) {
                return Mono.just(BonusGameBuyStatus.error(validate));
            }

            return userSessionService.findByUserIdAndGameTypeAndSessionState(
                    gameBuy.getUserId(),
                    BonusGameType.valueOf(gameBuy.getGameType()),
                    List.of(SessionState.START, SessionState.IN_PROGRESS))
                .flatMap(oldSession -> {
                    if (StringUtils.isNotBlank(gameBuy.getConsumableId())) {
                        var txId = oldSession.getUuid() + "_" + gameBuy.getConsumableId();

                        return consumePoints(gameBuy, calculatedPrice, txId)
                                .thenReturn(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
                    }

                    return Mono.just(new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()));
                })
                .switchIfEmpty(Mono.defer(() -> {
                    if (needConsume) {
                        return consumePointsAndCreateNewSession(gameBuy, calculatedPrice, UUID.randomUUID());
                    }

                    return createNewSession(null, gameBuy, calculatedPrice, UUID.randomUUID());
                }));
        })
        .flatMap(status -> {
            if (status.getStatus() != PurchaseStatus.SUCCESS || StringUtils.isBlank(gameBuy.getConsumableId())) {
                return Mono.just(status);
            }

            return updateConsumables(status, gameBuy);
        })
        .doOnRequest(request -> log.debug("buyGame {}", gameBuy))
        .doOnError(error -> log.error("Error when buyGame: {}", error.getMessage(), error));
    }

    private Mono<BonusGameBuyStatus> updateConsumables(BonusGameBuyStatus status, BonusGameBuy gameBuy) {
        if (StringUtils.isBlank(gameBuy.getConsumableId())) return Mono.just(status);

        UUID consumableId;
        try {
            consumableId = UUID.fromString(gameBuy.getConsumableId());
        } catch (Exception e) {
            log.error("Invalid consumableId: {}", gameBuy.getConsumableId(), e);
            return Mono.just(status);
        }

        var sessionUUID = status.getSessionUUID();

        return userSessionService.findByUUID(sessionUUID)
            .flatMap(session -> betJsonParser.parseConsumablesOrEmptyReactive(session.getBet())
                .flatMap(consumables -> {
                    var opt = consumables.stream()
                            .filter(c -> consumableId.equals(c.getId()))
                            .findFirst();

                    if (opt.isPresent()) {
                        if (!opt.get().isAvailable()) {
                            log.warn("Consumable {} already used in session {}", consumableId, sessionUUID);
                            return Mono.just(status);
                        }

                        Consumable consumable = opt.get();
                        consumable.setAvailable(false);
                        status.setConsumables(consumables);

                        return persistBet(session, consumables, sessionUUID)
                                .thenReturn(status);
                    } else {
                        return consumablesRepository.findById(consumableId)
                            .flatMap(entity -> {
                                var updatedList = new ArrayList<>(consumables);

                                var newConsumable = Consumable.builder()
                                    .id(entity.getId())
                                    .name(entity.getName())
                                    .price(entity.getPrice())
                                    .weight(entity.getWeight())
                                    .iconUrl(entity.getIconUrl())
                                    .available(entity.getAvailable())
                                    .build();

                                updatedList.add(newConsumable);
                                status.setConsumables(updatedList);

                                return persistBet(session, updatedList, sessionUUID)
                                        .thenReturn(status);
                            })
                            .switchIfEmpty(Mono.defer(() -> {
                                log.error("Consumable {} not found", consumableId);
                                return Mono.just(status);
                            }));
                    }
                })
            )
            .switchIfEmpty(Mono.defer(() -> {
                log.error("Session {} not found", sessionUUID);
                return Mono.just(status);
            }));
    }

    private Mono<Void> persistBet(UserSession session, List<Consumable> consumables, UUID sessionUUID) {
        var bet = session.getBet();
        var json = BetDataService.toSessionJsonBetData(
                betJsonParser.parseIntegerOrEmpty(bet, "mode"),
                betJsonParser.parseIntegerOrEmpty(bet, "price"),
                betJsonParser.parseIntegerOrEmpty(bet, "indexPrice"),
                consumables);

        return Mono.fromRunnable(() -> userSessionService.updateBet(sessionUUID, json))
                .then();
    }
}
