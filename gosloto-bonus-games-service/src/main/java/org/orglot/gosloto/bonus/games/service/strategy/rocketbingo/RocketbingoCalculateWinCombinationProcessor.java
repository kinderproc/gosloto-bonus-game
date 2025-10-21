package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.enums.RocketbingoTypes;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Component
public class RocketbingoCalculateWinCombinationProcessor {

  /** Класс для генерации случайных чисел в итоговой комбинации */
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
    List<Integer> winIndexNumbers =
        type.getWinningNumbers()
            .get(RANDOM.nextInt(type.getWinningNumbers().size()));
    return generateWinCombination(combination, winIndexNumbers, type);
  }

  /**
   * Генерирует ОДНУ выигрышную комбинацию для НЕСКОЛЬКИХ купонов.
   * Учитывает все типы выигрышей всех купонов одновременно.
   *
   * @param playerCombinations список комбинаций игроков
   * @param types список типов выигрышей для каждого купона
   * @return единая выигрышная комбинация для всех купонов
   */
  public List<Integer> calculateCombined(List<List<Integer>> playerCombinations, List<RocketbingoTypes> types) {
    if (playerCombinations.size() != types.size()) {
      throw new IllegalArgumentException("Combinations and types must have the same size");
    }
    for (List<Integer> combination : playerCombinations) {
      if (combination.size() != GAME_DIGIT_COUNT) {
        throw new IllegalArgumentException("All combinations must contain exactly 24 numbers.");
      }
      if (!combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
        throw new IllegalArgumentException("All combinations must contain numbers from 1 to 75.");
      }
    }
    boolean hasWinningType = types.stream().anyMatch(type -> type != RocketbingoTypes.WITHOUT);
    if (!hasWinningType) {
      return generateLoseCombinationForAll(playerCombinations);
    }
    Set<Integer> requiredNumbers = new HashSet<>();
    int maxTypeOrder = 0;
    for (int i = 0; i < types.size(); i++) {
      RocketbingoTypes type = types.get(i);
      if (type == RocketbingoTypes.WITHOUT) {
        continue;
      }
      var playerCombination = playerCombinations.get(i);
      var winIndexNumbers = type.getWinningNumbers().get(RANDOM.nextInt(type.getWinningNumbers().size()));
      for (int index : winIndexNumbers) {
        int number = playerCombination.get(index - 1);
        requiredNumbers.add(number);
      }
      maxTypeOrder = Math.max(maxTypeOrder, type.getMaxOrderNumber());
    }
    int actualMaxOrder = Math.max(maxTypeOrder, requiredNumbers.size());
    if (actualMaxOrder > MAX_NUMBER_COUNT) {
      throw new IllegalStateException("Required numbers count exceeds maximum combination size: " +
          actualMaxOrder + " > " + MAX_NUMBER_COUNT);
    }
    return generateCombinedWinCombination(requiredNumbers, actualMaxOrder);
  }

  /**
   * Генерирует выигрышную комбинацию на основе объединенных требований всех купонов
   */
  private List<Integer> generateCombinedWinCombination(Set<Integer> requiredNumbers, int maxOrder) {
    List<Integer> winCombination = new ArrayList<>(Collections.nCopies(MAX_NUMBER_COUNT, null));
    Set<Integer> used = new HashSet<>(requiredNumbers);
    List<Integer> pool = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
        .filter(n -> !used.contains(n))
        .boxed()
        .collect(Collectors.toCollection(ArrayList::new));
    Collections.shuffle(pool, RANDOM);
    int pos = 0;
    List<Integer> requiredList = new ArrayList<>(requiredNumbers);
    Collections.shuffle(requiredList, RANDOM);
    for (int n : requiredList) {
      winCombination.set(pos++, n);
    }
    while (pos < maxOrder) {
      winCombination.set(pos++, pool.remove(pool.size() - 1));
    }
    Collections.shuffle(winCombination.subList(0, maxOrder), RANDOM);
    for (int i = maxOrder; i < MAX_NUMBER_COUNT; i++) {
      winCombination.set(i, pool.remove(pool.size() - 1));
    }

    return winCombination;
  }

  /**
   * Генерирует проигрышную комбинацию для всех купонов
   */
  private List<Integer> generateLoseCombinationForAll(List<List<Integer>> playerCombinations) {
    return Stream.generate(this::randomCombination)
        .filter(randomCombination -> playerCombinations.stream()
            .allMatch(playerComb -> !isWinCombination(randomCombination, playerComb)))
        .findFirst()
        .orElseThrow();
  }

  private List<Integer> generateWinCombination(List<Integer> player, List<Integer> indexes, RocketbingoTypes type) {
    List<Integer> winCombination = new ArrayList<>(Collections.nCopies(MAX_NUMBER_COUNT, null));
    var used = new HashSet<>();
    List<Integer> requiredNumbers = new ArrayList<>();
    for (int index : indexes) {
      int number = player.get(index - 1);
      requiredNumbers.add(number);
      used.add(number);
    }
    List<Integer> pool = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
        .filter(n -> !used.contains(n))
        .boxed()
        .collect(Collectors.toCollection(ArrayList::new));
    Collections.shuffle(pool, RANDOM);
    int pos = 0;
    var maxOrder = type.getMaxOrderNumber();
    for (int n : requiredNumbers) {
      winCombination.set(pos++, n);
    }
    while (pos < maxOrder) {
      winCombination.set(pos++, pool.remove(pool.size() - 1));
    }
    Collections.shuffle(winCombination.subList(0, maxOrder), RANDOM);
    for (int i = maxOrder; i < MAX_NUMBER_COUNT; i++) {
      winCombination.set(i, pool.remove(pool.size() - 1));
    }
    return winCombination;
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
