package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationStrategy;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.mapper.RocketbingoWinCombinationMapper;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoCombinationData;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCombinationCalculateData;
import reactor.core.publisher.Mono;

import java.util.List;

@RequiredArgsConstructor
public class RocketbingoCalcWinCombinationStrategy implements LotteryGameCalculateWinCombinationStrategy<RocketbingoCombinationData,
        RocketbingoWinCombinationCalculateData> {

    private final RocketbingoCalculateWinCombinationProcessor combinationProcessor;

    @Override
    public Mono<RocketbingoWinCombinationCalculateData> calculate(RocketbingoCombinationData data) {
        List<Integer> winComb = combinationProcessor.calculate(
                RocketbingoWinCombinationMapper.MAPPER.toRocketbingoWinCombinationCalculateData(data)
        );

        return Mono.just(new RocketbingoWinCombinationCalculateData().setPlayed(winComb));
    }

    @Override
    public BonusGameType getGameType() {
        return BonusGameType.BINGOLUKOMORIE;
    }
}
