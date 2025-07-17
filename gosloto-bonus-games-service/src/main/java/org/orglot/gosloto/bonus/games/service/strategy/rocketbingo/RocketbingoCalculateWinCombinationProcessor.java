package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.enums.RocketbingoTypes;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class RocketbingoCalculateWinCombinationProcessor {

    private static final Random RANDOM = new Random();

    /** Максимальное количество чисел в комбинации рокетбинго */
    private static final int GAME_DIGIT_COUNT = 24;

    /** Минимальное допустимое значение числа в комбинации рокетбинго */
    private static final int MIN_NUMBER = 1;

    /** Максимальное допустимое значение числа в комбинации рокетбинго */
    private static final int MAX_NUMBER = 75;

    /** Максимальное количество чисел для генерации выигрышной комбинации */
    private static final int MAX_NUMBER_COUNT = 35;

    public List<Integer> calculate(List<Integer> combination) {
        if (combination.size() != GAME_DIGIT_COUNT) {
            throw new IllegalArgumentException("Combination must contain at least 24 numbers.");
        }
        if (!combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
            throw new IllegalArgumentException("Combination must contain numbers from 1 to 75.");
        }
        var types = RocketbingoTypes.values();
        var typeNumber = generateNumber(types.length);
        var type = types[typeNumber];
        if (type == RocketbingoTypes.WITHOUT) {
            return RANDOM.ints(MIN_NUMBER, MAX_NUMBER + 1)
                    .limit(MAX_NUMBER_COUNT)
                    .boxed()
                    .toList();
        }
        var winningPos = type.getWinningNumbers();
        var winningPosIndex = generateNumber(winningPos.size());
        var nonChangedCombination = winningPos.get(winningPosIndex);
        List<Integer> result = new ArrayList<>();
        for (int i = 1; i <= MAX_NUMBER_COUNT; i++) {
            if (nonChangedCombination.contains(i)) {
                result.add(combination.get(i - 1));
            } else {
                result.add(generateExtra());
            }
        }
        return result;
    }

    private int generateExtra() {
        return MIN_NUMBER + RANDOM.nextInt(MAX_NUMBER - MIN_NUMBER + 1);
    }

    private int generateNumber(int max) {
        return RANDOM.nextInt(max);
    }
}
