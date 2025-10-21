package org.orglot.gosloto.bonus.games.repo;

import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsersPuzzleItemRepository {

  Mono<Integer> save(long puzzleItemId, long puzzleId, long userId);

  Mono<Integer> deleteAllByPuzzleIdAndUserId(long puzzleId, long userId);

  Flux<UserPuzzleItem> getUserPuzzleItems(long userId, long puzzleId);

  Flux<UserPuzzleItem> getAllUserPuzzleItems(long userId);
}
