package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.promo.PromoWalletGrpcClient;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static org.orglot.gosloto.bonus.games.service.BetDataService.DEFAULT_PRICE;
import static org.orglot.gosloto.bonus.games.service.BetDataService.MODE;

@Slf4j
@Service
@RequiredArgsConstructor
public class RewardService {

    private final PrizeService prizeService;
    private final PuzzleItemService puzzleItemService;
    private final UserSessionService userSessionService;
    private final PurchaseService purchaseService;
    private final BonusGameSettingsService bonusGameService;
    private final PromoWalletGrpcClient promoWalletGrpcClient;

    public Mono<List<Reward>> getAndApplyRewards(UserSession userSession, String mobile) {
        var gameType = BonusGameType.valueOf(userSession.getGameType());
        var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
        var modes = bonusGameService.getModes(gameType);
        var price = BetDataService.getBetPrice(bet, modes);
        if (Objects.isNull(price) || price.equals(DEFAULT_PRICE)) {
            return Mono.just(Collections.emptyList());
        }
        var rewards = prizeService.getRewards(gameType, Integer.parseInt(bet.get(MODE)), price);
        if (Objects.isNull(rewards)) {
            return Mono.just(Collections.emptyList());
        }
        return Flux.fromIterable(rewards)
                .flatMap(reward -> apply(reward, userSession, mobile))
                .collectList();
    }

    private Mono<Reward> apply(Reward reward, UserSession userSession, String mobile) {
        return switch (reward.getType()) {
            case RANDOM_PUZZLE_ITEM_NOT_USED -> applyPuzzleItemReward(reward, userSession);
            case BONUS -> applyBonusReward(reward, userSession, mobile);
            case CURRENCY -> applyCurrencyReward(reward, userSession);
            case EMPTY -> null;
        };
    }

    private Mono<Reward> applyPuzzleItemReward(Reward reward, UserSession userSession) {
        return puzzleItemService.getRandomNotUsed(userSession.getUserId())
                .flatMap(randomPuzzleItemNotUsed -> {
                    reward.setUrl(randomPuzzleItemNotUsed.getUrl());
                    reward.setId(randomPuzzleItemNotUsed.getPuzzleItemId());
                    return userSessionService.updatePuzzleItemId(userSession.getUuid(), randomPuzzleItemNotUsed.getPuzzleItemId())
                            .map(result -> reward);
                })
            .doOnError(error -> log.error("Error when applyPuzzleItemReward: {}", error.getMessage()))
            .onErrorResume(ex -> Mono.empty());
    }

    private Mono<Reward> applyBonusReward(Reward reward, UserSession userSession, String mobile) {
        return Mono.fromCallable(() -> purchaseService.refillBonus(reward.getValue(), userSession.getGameType(),
                        mobile, userSession.getUuid()))
                .filter(refillSuccess -> refillSuccess)
                .flatMap(result -> Mono.just(reward))
                .doOnError(error -> log.error("Error when applyBonusReward: {}", error.getMessage()))
                .onErrorResume(ex -> Mono.empty());
    }

    private Mono<Reward> applyCurrencyReward(Reward reward, UserSession userSession) {
        return promoWalletGrpcClient.getPromotionOperation().changeWalletBalance(userSession.getUserId(),
                reward.getSubType(), reward.getValue())
            .filter(refillSuccess -> Boolean.TRUE)
            .flatMap(result -> Mono.just(reward))
            .doOnError(error -> log.error("Error when applyCurrency: {}", error.getMessage()))
            .onErrorResume(ex -> Mono.empty());
    }
}
