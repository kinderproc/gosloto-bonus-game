package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateResult;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.RocketbingoCalculateWinCombinationProcessor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Validated
@RequiredArgsConstructor
public class RocketbingoCalcWinCombinationService implements LotteryGameCalculateWinCombinationService<NardsWinCalculateData> {

    private final RocketbingoCalculateWinCombinationProcessor combinationProcessor;

    @Override
    public Mono<NardsWinCalculateResult> calculate(NardsWinCalculateData data) {
        List<Integer> winComb = combinationProcessor.calculate(data.getCombination());
        return Mono.just(new NardsWinCalculateResult()
                .setWinCombination(winComb));
    }

    @Override
    public BonusGameType getGameType() {
        return BonusGameType.BINGOLUKOMORIE;
    }
}
