package org.orglot.gosloto.bonus.games.service.strategy.ruslotto;

import org.orglot.gosloto.bonus.games.service.strategy.ruslotto.enums.RuslottoTypes;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
public class RuslottoCalculateWinCombinationProcessor {

  /** Класс для генерации случайных чисел в итоговой комбинации */
  private static final Random RANDOM = new Random();

  /** Максимальное количество чисел в комбинации русского бочонка */
  private static final int GAME_DIGIT_COUNT = 30;

  /** Минимальное допустимое значение числа в комбинации русского бочонка */
  private static final int MIN_NUMBER = 1;

  /** Максимальное допустимое значение числа в комбинации русского бочонка */
  private static final int MAX_NUMBER = 90;

  /** Максимальное количество чисел для генерации выигрышной комбинации */
  private static final int MAX_NUMBER_COUNT = 89;

  public List<Integer> calculate(List<Integer> combination, RuslottoTypes type) {
    if (combination.size() != GAME_DIGIT_COUNT) {
      throw new IllegalArgumentException("Combination must contain exactly 30 numbers.");
    }
    if (!combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
      throw new IllegalArgumentException("Combination must contain numbers from 1 to 90.");
    }
    List<Integer> userNums = new ArrayList<>(combination);
    // для проигрышной комбинации убираем одно из чисел пользователя
    if (type == RuslottoTypes.WITHOUT_WIN) {
      var userNumForDelete = userNums.get(RANDOM.nextInt(userNums.size()));
      List<Integer> result = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
          .boxed()
          .filter(n -> n != userNumForDelete)
          .collect(Collectors.toCollection(ArrayList::new));
      Collections.shuffle(result, RANDOM);
      return result;
    }
    var positionWinningCombination = type.getNumberInCombination();
    List<Integer> availableNumbers = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
        .boxed()
        .collect(Collectors.toCollection(ArrayList::new));
    List<Integer> winCombinationWithUserNums = new ArrayList<>(positionWinningCombination);
    Collections.shuffle(userNums, RANDOM);
    winCombinationWithUserNums.addAll(userNums);
    availableNumbers.removeAll(userNums);
    var needToFill = positionWinningCombination - userNums.size();
    if (needToFill > 0) {
      Collections.shuffle(availableNumbers, RANDOM);
      winCombinationWithUserNums.addAll(availableNumbers.subList(0, needToFill));
      availableNumbers.subList(0, needToFill).clear();
    }
    Collections.shuffle(winCombinationWithUserNums.subList(0, positionWinningCombination), RANDOM);
    // позиция в массиве выигрышной комбинации на которую надо установить одно из чисел пользователя
    // для того что бы указать что пользователь выиграл именно на этом ходу
    var userNumPos = positionWinningCombination - 1;
    if (!userNums.contains(winCombinationWithUserNums.get(userNumPos))) {
      int singleIndexUserNumber = -1;
      for (int i = 0; i < winCombinationWithUserNums.size(); i++) {
        if (userNums.contains(winCombinationWithUserNums.get(i))) {
          singleIndexUserNumber = i;
          break;
        }
      }
      Collections.swap(winCombinationWithUserNums, userNumPos, singleIndexUserNumber);
    }
    var remainingNumbersSize = MAX_NUMBER_COUNT - positionWinningCombination;
    Collections.shuffle(availableNumbers, RANDOM);
    List<Integer> remainingNumbers = remainingNumbersSize > 0 ?
        new ArrayList<>(availableNumbers.subList(0, remainingNumbersSize)) : Collections.emptyList();
    List<Integer> result = new ArrayList<>(MAX_NUMBER_COUNT);
    result.addAll(winCombinationWithUserNums);
    result.addAll(remainingNumbers);
    return result;
  }

}
