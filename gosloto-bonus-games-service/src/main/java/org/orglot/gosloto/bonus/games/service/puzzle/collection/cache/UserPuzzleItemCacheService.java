package org.orglot.gosloto.bonus.games.service.puzzle.collection.cache;

import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface UserPuzzleItemCacheService {

  Flux<Long> getUserPuzzleItemIds(long userId);

  /**
   * Удаление элементов всех пазлов для пользователя из кеша
   * @param userId Идентификатор пользователя
   * @return Void
   */
  Mono<Void> deleteUserPuzzleItems(long userId);

  /**
   * Удаление элементов одного пазла для пользователя из кеша
   * @param userId Идентификатор пользователя
   * @param puzzleId Идентификатор пазла
   * @return Void
   */
  Mono<Void> deleteUserPuzzleItems(long userId, long puzzleId);

  /**
   * Получение количества элементов пазла из кеша
   * @param userId Идентификатор пользователя
   * @param puzzleId Идентификатор пазла
   * @return Число элементов или empty, если кеша нет, или записи для пазла нет, или в записи null, или в записи пустая строка
   */
  Mono<Integer> getUserPuzzleItemsCount(long userId, long puzzleId);

  Mono<Void> saveUserPuzzleItemIds(List<Long> puzzleItemIds, long userId, long puzzleId);
  
  Mono<Void> saveAllUserPuzzleItemIds(List<UserPuzzleItem> allPuzzleItemIds, long userId);
}
