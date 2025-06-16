package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.enums.RocketbingoTypes;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoCalculateData;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.IntStream;

@Component
public class RocketbingoCalculateWinCombinationProcessor {

    private static final Random RANDOM = new Random();
    private static final int GAME_DIGIT_COUNT = 24;
    private static final int MIN_NUMBER = 1;
    private static final int MAX_NUMBER = 75;

    public List<Integer> calculate(RocketbingoCalculateData data) {
        List<Integer> combination = data.getNumbers();

        if (combination.size() != GAME_DIGIT_COUNT) {
            throw new IllegalArgumentException("Combination must contain at least 24 numbers.");
        }
        if (combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
            throw new IllegalArgumentException("Combination must contain numbers from 1 to 75.");
        }
        var winningTypes = getWinningTypes(combination, data.getWinningNumbers());
        if (winningTypes.isEmpty()) {
            return IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER).boxed().limit(GAME_DIGIT_COUNT).toList();
        }
        return winningTypes.stream()
                .sorted(Comparator.comparingInt(RocketbingoTypes::getMaxOrderNumber))
                .map(type -> getCombination(type, combination, data.getWinningNumbers()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Types must be not empty"));
    }

    private List<Integer> getCombination(RocketbingoTypes type, List<Integer> userCombination, List<Integer> winPositions) {
        var list = new ArrayList<Integer>();
        List<Integer> positions = type.getWinningNumbers().stream()
                .filter(numbers -> type.getWinningNumbers().size() == 1 ||
                                   isWinningPositions(userCombination, winPositions, numbers, type.getMaxOrderNumber()))
                .findAny()
                .orElseThrow(() -> new IllegalArgumentException("Winning positions must be not empty"));
        for (int i = 0; i < GAME_DIGIT_COUNT; i++) {
            int number = userCombination.get(i);
            if (positions.contains(i + 1)) {
                list.add(number);
            } else {
                int newNum = number;
                while (newNum == number) {
                    newNum = generateExtra();
                }
                list.add(newNum);
            }
        }
        return list;
    }

    private List<RocketbingoTypes> getWinningTypes(List<Integer> userCombination, List<Integer> winningCombination) {
        return Arrays.stream(RocketbingoTypes.values())
                .filter(type -> type.getWinningNumbers().stream()
                        .anyMatch(position -> isWinningPositions(userCombination, winningCombination, position, type.getMaxOrderNumber())))
                .toList();
    }

    private boolean isWinningPositions(List<Integer> userCombination,
                                       List<Integer> winningCombination,
                                       List<Integer> positions,
                                       int maxOrderNumber) {
        return positions.stream()
                .allMatch(winningPosition -> inWinningPosition(winningPosition, userCombination, winningCombination, maxOrderNumber));
    }

    private boolean inWinningPosition(Integer winningPosition,
                                      List<Integer> userCombination,
                                      List<Integer> winningCombination,
                                      int maxOrderNumber) {
        if (maxOrderNumber < winningPosition) {
            return false;
        }
        int pos = winningPosition - 1;
        return Objects.equals(userCombination.get(pos), winningCombination.get(pos));
    }

    private int generateExtra() {
        return RANDOM.nextInt(MIN_NUMBER, MAX_NUMBER + 1);
    }
}
