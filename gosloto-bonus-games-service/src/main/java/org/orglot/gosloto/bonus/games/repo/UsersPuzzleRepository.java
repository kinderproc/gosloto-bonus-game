package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.model.UserPuzzleWithCollectedCount;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsersPuzzleRepository {

  Mono<Integer> save(UserPuzzle userPuzzle);

  Mono<Integer> saveOrUpdateCollectedTrue(@NonNull UserPuzzle userPuzzle);

  Mono<UserPuzzle> findByUserIdAndPuzzleId(long userId, long puzzleId);

  Mono<Integer> updateCollectedStatusFalseAndIncrementCollectedCount(long userId, long puzzleId);

  Flux<UserPuzzleWithCollectedCount> findCollectedAtLeastOnceByUserId(long userId);
}
