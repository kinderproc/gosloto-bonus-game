package org.orglot.gosloto.bonus.games.service.puzzle.collection.cache;

import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface UserPuzzleItemCacheService {

  Flux<Long> getUserPuzzleItemIds(long userId);

  Mono<Void> deleteUserPuzzleItems(long userId, long puzzleId);

  Mono<Integer> getUserPuzzleItemsCount(long userId, long puzzleId);

  Mono<Void> saveUserPuzzleItemIds(List<Long> puzzleItemIds, long userId, long puzzleId);
  
  Mono<Void> saveAllUserPuzzleItemIds(List<UserPuzzleItem> allPuzzleItemIds, long userId);
}
