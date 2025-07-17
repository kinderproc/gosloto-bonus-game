package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.RocketbingoCalculateWinCombinationProcessor;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCalculateResult;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCombinationCalculateData;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Validated
@RequiredArgsConstructor
@SuppressWarnings("LineLength")
public class RocketbingoCalcWinCombinationService implements LotteryGameCalculateWinCombinationService<RocketbingoWinCombinationCalculateData, RocketbingoWinCalculateResult> {

    private final RocketbingoCalculateWinCombinationProcessor combinationProcessor;

    @Override
    public Mono<RocketbingoWinCalculateResult> calculate(RocketbingoWinCombinationCalculateData data) {
        List<Integer> winComb = combinationProcessor.calculate(data.getPlayed());
        return Mono.just(new RocketbingoWinCalculateResult()
                .setWinCombination(winComb));
    }

    @Override
    public BonusGameType getGameType() {
        return BonusGameType.BINGOLUKOMORIE;
    }
}
