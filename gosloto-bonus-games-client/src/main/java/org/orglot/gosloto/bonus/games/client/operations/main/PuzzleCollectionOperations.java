package org.orglot.gosloto.bonus.games.client.operations.main;

import reactor.core.publisher.Mono;

public interface PuzzleCollectionOperations {

  /**
   * Метод снимает признак, что коллекция пазлов пользователя собрана, увеличивает счетчик сбора коллекции и начисляет пользователю бонусы
   * @param userId ид пользователя
   * @param puzzleId ид пазла
   * @param mobile номер телефона пользователя
   */
  Mono<Void> collectPuzzleAndRefillBonusToUser(long userId, long puzzleId, String mobile);
}
