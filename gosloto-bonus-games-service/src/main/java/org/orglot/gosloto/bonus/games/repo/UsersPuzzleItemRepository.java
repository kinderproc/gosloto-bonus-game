package org.orglot.gosloto.bonus.games.repo;

import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsersPuzzleItemRepository {

  Mono<Integer> save(Long puzzleItemId, Long puzzleId, Long userId);

  Mono<Integer> deleteAllByPuzzleIdAndUserId(Long puzzleId, Long userId);

  Flux<UserPuzzleItem> getUserPuzzleItems(Long userId, Long puzzleId);

  Flux<UserPuzzleItem> getAllUserPuzzleItems(Long userId);
}
