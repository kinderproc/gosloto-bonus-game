package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.model.UserPuzzleWithCollectedCount;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPuzzleService {
  private final UsersPuzzleRepository usersPuzzleRepository;

  protected Flux<UserPuzzleWithCollectedCount> findCollectedPuzzlesAtLeastOnceByUserId(long userId) {
    return usersPuzzleRepository.findCollectedAtLeastOnceByUserId(userId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(
                String.format("Error when findCollectedPuzzlesAtLeastOnceByUserId %s %s", userId, e.getMessage()))));
  }

  protected Mono<Integer> updateCollectedStatusFalseAndIncrementCollectedCount(long userId, long puzzleId) {
    return usersPuzzleRepository.updateCollectedStatusFalseAndIncrementCollectedCount(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when update collected user puzzle %s %s", userId, puzzleId))))
        .switchIfEmpty(Mono.error(
            new RuntimeException(String.format("Error when update collected user puzzle (empty) %s %s", userId, puzzleId))
        ));
  }

  protected Mono<Integer> saveOrUpdateUserPuzzleCollectedStatusTrue(long userId, long puzzleId) {
    return usersPuzzleRepository.saveOrUpdateCollectedTrue(UserPuzzle.buildCollectedUserPuzzle(userId, puzzleId))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save collected user puzzle %s %s", userId, puzzleId))));
  }

  protected Mono<Integer> saveUserPuzzle(long userId, long puzzleId, Instant exchangeDate) {
    return usersPuzzleRepository.save(UserPuzzle.buildUserPuzzle(userId, puzzleId, Boolean.FALSE, 1, exchangeDate))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save user puzzle %s %s", userId, puzzleId))));
  }

  protected Mono<UserPuzzle> findUserPuzzle(long userId, long puzzleId) {
    return usersPuzzleRepository.findByUserIdAndPuzzleId(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(
                String.format("Error when findByUserIdAndPuzzleId %s %s %s", userId, puzzleId, e.getMessage()))));
  }

  /**
   * Получение пользовательских пазлов по списку ID пазлов
   *
   * @param userId    идентификатор пользователя  
   * @param puzzleIds список идентификаторов пазлов
   * @return поток пользовательских пазлов
   */
  public Mono<List<UserPuzzle>> findUserPuzzlesByPuzzleIds(long userId, List<Long> puzzleIds) {
    if (puzzleIds == null || puzzleIds.isEmpty()) {
      return Mono.just(List.of());
    }
    
    return usersPuzzleRepository.findByUserIdAndPuzzleIds(userId, puzzleIds)
        .onErrorResume(e -> {
          log.error("Error when findUserPuzzlesByPuzzleIds for user {} with puzzleIds {}", userId, puzzleIds, e);
          return Mono.error(new RuntimeException(
              String.format("Error when findUserPuzzlesByPuzzleIds %s %s", userId, puzzleIds)));
        })
        .collectList()
        .defaultIfEmpty(List.of());
  }

}
