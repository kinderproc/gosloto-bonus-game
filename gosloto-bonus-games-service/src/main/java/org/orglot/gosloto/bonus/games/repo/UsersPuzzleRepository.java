package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import reactor.core.publisher.Mono;

public interface UsersPuzzleRepository {

  Mono<Void> save(UserPuzzle userPuzzle);

  Mono<Void> updateCollectedStatusTrue(Long userId, Long puzzleId);

  Mono<UserPuzzle> findByUserIdAndPuzzleId(Long userId, Long puzzleId);

  Mono<Boolean> exist(Long userId, Long puzzleId);

  Mono<Boolean> existCollected(Long userId, Long puzzleId);

  Mono<Integer> updateCollectedStatusFalseAndIncrementCollectedCount(Long userId, Long puzzleId);
}
