package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {

  private final PuzzleItemRepository puzzleItemRepository;
  private final UsersPuzzleRepository usersPuzzleRepository;

  public Mono<PuzzleItem> getRandomNotUsed(Long userId) {
    return puzzleItemRepository.findAllByUserNotUsed(userId)
        .flatMap(possiblePuzzleItems -> {
          var puzzleItemList = new ArrayList<>(possiblePuzzleItems);
          Collections.shuffle(puzzleItemList);
          var possiblePuzzleItem = puzzleItemList.stream().findFirst();
          return possiblePuzzleItem.map(Mono::just).orElseGet(Mono::empty);
        })
        .onErrorResume(e -> {
          log.error("Error when get random not used puzzle item for user {}, error: ", userId, e);
          return Mono.empty();
        });
  }

  public Mono<Boolean> checkCollectedByUserIdAndSetCollectedIfNeeded(Long userId, Long puzzleId) {
    return isCollectedUserPuzzle(userId, puzzleId)
        .flatMap(isCollected -> {
          if (isCollected) {
            return updateUserPuzzleCollected(userId, puzzleId).then(Mono.just(Boolean.TRUE));
          }
          return Mono.just(Boolean.TRUE);
        });
  }

  private Mono<Void> updateUserPuzzleCollected(Long userId, Long puzzleId) {
    return existUserPuzzle(userId, puzzleId)
        .flatMap(exist -> {
          if (exist) {
            return updateUserPuzzleCollectedStatusTrue(userId, puzzleId);
          }
          return saveUserPuzzleCollectedStatusTrue(userId, puzzleId);
        });
  }

  private Mono<Boolean> existUserPuzzle(Long userId, Long puzzleId) {
    return usersPuzzleRepository.exist(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(
                String.format("Error when check exist user puzzle %s %s %s", userId, puzzleId, e.getMessage()))))
        .switchIfEmpty(
            Mono.error(new RuntimeException(String.format("Error when check exist user puzzle (empty) %s %s", userId, puzzleId))));
  }

  private Mono<Boolean> isCollectedUserPuzzle(Long userId, Long puzzleId) {
    return puzzleItemRepository.isCollectedByUser(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when check collected user puzzle %s %s", userId, puzzleId))))
        .switchIfEmpty(
            Mono.error(new RuntimeException(String.format("Error when check collected user puzzle (empty) %s %s", userId, puzzleId))));
  }

  private Mono<Void> updateUserPuzzleCollectedStatusTrue(Long userId, Long puzzleId) {
    return usersPuzzleRepository.updateCollectedStatusTrue(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when update collected user puzzle %s %s", userId, puzzleId))));
  }

  private Mono<Void> saveUserPuzzleCollectedStatusTrue(Long userId, Long puzzleId) {
    return usersPuzzleRepository.save(UserPuzzle.buildCollectedUserPuzzle(userId, puzzleId))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save collected user puzzle %s %s", userId, puzzleId))));
  }

}
