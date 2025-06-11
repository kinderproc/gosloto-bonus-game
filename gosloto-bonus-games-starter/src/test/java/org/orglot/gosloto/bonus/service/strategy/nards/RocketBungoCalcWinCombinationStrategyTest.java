package org.orglot.gosloto.bonus.service.strategy.nards;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.RepeatedTest;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.RocketbingoCalcWinCombinationStrategy;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.RocketbingoCalculateWinCombinationProcessor;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoCombinationData;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCombinationCalculateData;
import reactor.test.StepVerifier;

import java.util.stream.IntStream;

public class RocketBungoCalcWinCombinationStrategyTest {
    private final RocketbingoCalcWinCombinationStrategy testInstance =
            new RocketbingoCalcWinCombinationStrategy(
                    new RocketbingoCalculateWinCombinationProcessor()
            );

    @RepeatedTest(50)
    void testNoWinningCombination() {
        var playerCombination = IntStream.rangeClosed(1, 1).limit(24).boxed().toList();
        var winningCombination = IntStream.rangeClosed(10, 20).limit(24).boxed().toList();
        RocketbingoCombinationData rocketbingoCombinationData = new RocketbingoCombinationData().setNumbers(playerCombination)
                .setStructured(new RocketbingoWinCombinationCalculateData().setPlayed(winningCombination));
        testInstance.calculate(rocketbingoCombinationData).as(StepVerifier::create)
                .assertNext(result -> {
                    Assertions.assertThat(result.getPlayed()).hasSize(24)
                            .allMatch(num -> !num.equals(1));
                }
        );
    }

    @RepeatedTest(50)
    void testWinningCombination() {
        var playerCombination = IntStream.rangeClosed(10, 10).limit(24).boxed().toList();
        var winningCombination = IntStream.rangeClosed(10, 10).limit(24).boxed().toList();
        RocketbingoCombinationData rocketbingoCombinationData = new RocketbingoCombinationData().setNumbers(playerCombination)
                .setStructured(new RocketbingoWinCombinationCalculateData().setPlayed(winningCombination));
        testInstance.calculate(rocketbingoCombinationData).as(StepVerifier::create)
                .assertNext(result -> {
                            Assertions.assertThat(result.getPlayed()).hasSize(24);
                            for (int i = 0; i< 6; i++){
                                Assertions.assertThat(result.getPlayed().get(i)).isEqualTo(10);
                            }
                        }
                );
    }
}
