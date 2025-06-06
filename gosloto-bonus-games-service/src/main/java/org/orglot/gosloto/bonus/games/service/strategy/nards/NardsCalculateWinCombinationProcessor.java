package org.orglot.gosloto.bonus.games.service.strategy.nards;

import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCombinationCalculateData;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

@Component
public class NardsCalculateWinCombinationProcessor {

  private static final Random RANDOM = new Random();
  private static final int GAME_DIGIT_COUNT = 8;

  public List<Integer> calculate(NardsWinCombinationCalculateData data) {
    Set<Integer> originalCombination = new HashSet<>(data.getCombination());
    // todo вынести валидацию выше
    if (originalCombination.size() != GAME_DIGIT_COUNT) {
      throw new IllegalArgumentException("Combination must contain at least 8 numbers.");
    }
    // Шаг 1: Замена от 5 до 8 чисел
    int combinationDigitCount = data.getCombinationDigitCount();
    int replaceCount = combinationDigitCount > 0 ?
        GAME_DIGIT_COUNT - combinationDigitCount :
        5 + RANDOM.nextInt(4);
    List<Integer> indices = new ArrayList<>();
    for (int i = 0; i < originalCombination.size(); i++) {
      indices.add(i);
    }
    Collections.shuffle(indices);
    List<Integer> indicesToReplace = indices.subList(0, replaceCount);

    List<Integer> availableNewValues = new ArrayList<>();

    for (int i = 1; i <= 20; i++) {
      if (!originalCombination.contains(i)) {
        availableNewValues.add(i);
      }
    }

    // Выбираем новые уникальные значения
    Collections.shuffle(availableNewValues);
    List<Integer> selectedNewValues = availableNewValues.subList(0, replaceCount);

    // Заменяем выбранные индексы
    List<Integer> modifiedCombination = new ArrayList<>(originalCombination);
    for (int i = 0; i < replaceCount; i++) {
      int indexToReplace = indicesToReplace.get(i);
      modifiedCombination.set(indexToReplace, selectedNewValues.get(i));
    }

    // Шаг 2: Обновляем extraCombination (1–4)
    List<Integer> extraCombination = data.getExtraCombination();
    int extraCombinationDigitCount = data.getExtraCombinationDigitCount();
    //todo валидация на то, что одна цифра
    if (CollectionUtils.isEmpty(extraCombination) || extraCombinationDigitCount > 0) {
      return modifiedCombination;
    }
    Integer oldExtra = extraCombination.get(0);
    Integer newExtra = IntStream.range(1, 4)
        .filter(i -> i != oldExtra)
        .boxed()
        .toList()
        .get(RANDOM.nextInt(2));
    modifiedCombination.add(newExtra);
    return modifiedCombination;
  }
}
