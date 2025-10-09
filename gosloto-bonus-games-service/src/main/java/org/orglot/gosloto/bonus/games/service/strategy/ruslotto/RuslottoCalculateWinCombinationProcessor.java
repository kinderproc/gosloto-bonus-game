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

  public List<Integer> calculate(List<Integer> combination, RuslottoTypes type) {
    if (combination.size() != GAME_DIGIT_COUNT) {
      throw new IllegalArgumentException("Combination must contain exactly 30 numbers.");
    }
    if (!combination.stream().allMatch(num -> num >= MIN_NUMBER && num <= MAX_NUMBER)) {
      throw new IllegalArgumentException("Combination must contain numbers from 1 to 90.");
    }
    if (type == RuslottoTypes.WITHOUT_WIN) {
      return Collections.emptyList();
    }
    var maxNumberCount = type.getNumberInCombination();
    List<Integer> availableNumbers = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
        .boxed()
        .collect(Collectors.toCollection(ArrayList::new));
    availableNumbers.removeAll(combination);
    int needToAdd = maxNumberCount - combination.size();
    Collections.shuffle(availableNumbers, RANDOM);
    var generatedNumbers = new ArrayList<>(availableNumbers.subList(0, needToAdd));
    List<Integer> resultList = new ArrayList<>(maxNumberCount);
    resultList.addAll(combination);
    resultList.addAll(generatedNumbers);
    Collections.shuffle(resultList, RANDOM);
    return resultList;
  }

}
