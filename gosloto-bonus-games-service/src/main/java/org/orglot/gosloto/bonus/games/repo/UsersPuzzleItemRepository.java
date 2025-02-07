package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.UserPuzzleItem;
import reactor.core.publisher.Mono;

public interface UsersPuzzleItemRepository {

  Mono<Integer> save(UserPuzzleItem userPuzzleItem);

  Mono<Integer> deleteAllByPuzzleIdAndUserId(Long puzzleId, Long userId);

  Mono<Boolean> isCollectedByUser(Long userId, Long puzzleId);
}
