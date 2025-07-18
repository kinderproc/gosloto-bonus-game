package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.enums.RocketbingoTypes;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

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

    public List<Integer> calculate(List<Integer> combination, RocketbingoTypes type) {
        if (combination.size() != GAME_DIGIT_COUNT) {
            throw new IllegalArgumentException("Combination must contain at least 24 numbers.");
        }
        if (!combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
            throw new IllegalArgumentException("Combination must contain numbers from 1 to 75.");
        }
        if (type == RocketbingoTypes.WITHOUT) {
            return generateLoseCombination(combination);
        }
        var winNumbersArray = type.getWinningNumbers();
        var isUserWin = !winNumbersArray.stream()
            .filter(combination::containsAll)
            .toList()
            .isEmpty();
        var winNumbers = winNumbersArray.get(RANDOM.nextInt(winNumbersArray.size()));
        return isUserWin ? generateWinCombination(winNumbers) : generateLoseCombination(combination);
    }

    private List<Integer> generateWinCombination(List<Integer> winNumbers) {
        List<Integer> draw = new ArrayList<>(winNumbers);
        while (draw.size() < MAX_NUMBER_COUNT) {
            draw.add(RANDOM.nextInt(MAX_NUMBER - MIN_NUMBER + 1) + MIN_NUMBER);
        }
        Collections.shuffle(draw, RANDOM);
        return draw;
    }

    private List<Integer> generateLoseCombination(List<Integer> combination) {
        return Stream.generate(this::randomCombination)
            .filter(randomCombination -> !isWinCombination(randomCombination, combination))
            .findFirst()
            .orElseThrow();
    }

    private List<Integer> randomCombination() {
        return RANDOM.ints(MIN_NUMBER, MAX_NUMBER + 1)
            .limit(MAX_NUMBER_COUNT)
            .boxed()
            .toList();
    }

    private boolean isWinCombination(List<Integer> randomCombination, List<Integer> combination) {
        return Arrays.stream(RocketbingoTypes.values())
            .filter(t -> t != RocketbingoTypes.WITHOUT)
            .flatMap(t -> t.getWinningNumbers().stream())
            .filter(combination::containsAll)
            .anyMatch(randomCombination::containsAll);
    }

}
