package org.orglot.gosloto.bonus.games.client.operations.main;

import org.orglot.bonus.games.model.response.DictionaryItem;
import org.orglot.bonus.games.model.response.UserPuzzleWithCollectedCount;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PuzzleCollectionOperations {

  /**
   * Метод снимает признак, что коллекция пазлов пользователя собрана, увеличивает счетчик сбора коллекции и начисляет пользователю бонусы
   * @param userId ид пользователя
   * @param puzzleId ид пазла
   * @param mobile номер телефона пользователя
   */
  Mono<Void> collectPuzzleAndRefillBonusToUser(long userId, long puzzleId, String mobile);

  /**
   * Метод возвращает отображаемые элементы справочника редкости пазлов
   * @return список элементов справочника редкости пазлов
   */
  Flux<DictionaryItem> getRaritiesDictionary();

  /**
   * Метод возвращает все элементы справочника редкости пазлов
   * @return список элементов справочника редкости пазлов
   */
  Flux<DictionaryItem> getRaritiesDictionaryFull();

  /**
   * Возвращает коллекции пазлов пользователя сгруппированных по типу
   * и с информацией по количеству обмена по каждой редкости из данной группы
   * @param userId ид пользователя
   *
   * @return коллекции пазлов пользователя сгруппированных по типу
   */
  Flux<UserPuzzleWithCollectedCount> getUserCollectionGroupingByType(long userId);

}
