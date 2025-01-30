package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.sql.Date;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleCollectionService {
  private static final String REFILL_DESCRIPTION = "collection_assemble";
  private final PuzzleRepository puzzleRepository;
  private final PuzzleItemRepository puzzleItemRepository;
  private final UsersPuzzleRepository usersPuzzleRepository;
  private final PurchaseService purchaseService;

  public Mono<List<BonusGameCollection>> getUserCollection(Long userId) {
    return Mono.zip(puzzleRepository.findAllByUserId(userId), puzzleItemRepository.findAllByUserCompleted(userId))
        .map(data -> {
          var itemsMap = data.getT2().stream()
              .collect(Collectors.groupingBy(PuzzleItemWithSessionCreateDate::getPuzzleId));
          return data.getT1().stream()
              .map(puzzle -> buildCollection(puzzle, itemsMap))
              .sorted(Comparator.comparing((BonusGameCollection s) -> Objects.nonNull(s.getPuzzleItems()) ?
                      s.getPuzzleItems().size() : 0, Comparator.reverseOrder())
                  .thenComparing(BonusGameCollection::getPuzzleID,
                      Comparator.nullsLast(Comparator.naturalOrder())))
              .collect(Collectors.toList());
        });
  }

  @Transactional(transactionManager = "connectionFactoryTransactionManager")
  public Mono<Void> collectAndRefillBonus(Long userId, Long puzzleId, String mobile) {
    return findByUserIdAndPuzzleId(userId, puzzleId)
        .flatMap(userPuzzle -> {
          if (userPuzzle.getCollected()) {
            return updateCollectedStatusFalseAndIncrementCollectedCount(userId, puzzleId)
                .map(r -> Boolean.TRUE);
          }
          log.warn("This puzzle {} not collected for user {}", puzzleId, userId);
          return Mono.just(Boolean.FALSE);
        })
        .switchIfEmpty(checkCollectedByUserIdAndCreateCollectedIfNeeded(userId, puzzleId))
        .flatMap(needRefill -> needRefill ? refillBonusToUserForCollectedPuzzle(puzzleId, mobile) : Mono.just(needRefill).then());
  }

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

  public Mono<Boolean> checkCollectedByUserIdAndCreateCollectedIfNeeded(Long userId, Long puzzleId) {
    return isCollectedUserPuzzle(userId, puzzleId)
        .flatMap(isCollected -> {
          if (isCollected) {
            return saveUserPuzzle(userId, puzzleId, Instant.now()).then(Mono.just(Boolean.TRUE));
          }
          return Mono.just(Boolean.FALSE);
        });
  }

  public Mono<Boolean> checkCollectedByUserIdAndUpdateCollectedIfNeeded(Long userId, Long puzzleId) {
    return isCollectedUserPuzzle(userId, puzzleId)
        .flatMap(isCollected -> {
          if (isCollected) {
            return updateUserPuzzleCollected(userId, puzzleId)
                .then(Mono.just(Boolean.TRUE));
          }
          log.error("This puzzle {} not collected for user {}", puzzleId, userId);
          return Mono.just(Boolean.FALSE);
        });
  }

  private Mono<Void> refillBonusToUserForCollectedPuzzle(Long puzzleId, String mobile) {
    return findPuzzleById(puzzleId)
        .flatMap(puzzle ->
            Mono.fromCallable(() -> purchaseService.refillBonus(Objects.nonNull(puzzle.getPrize()) ? puzzle.getPrize() : 0,
                    BonusRefillReason.ZBONUS_SHOP.name(), mobile, UUID.randomUUID(), null, null, REFILL_DESCRIPTION))
                .map(isSuccess -> {
                  if (!isSuccess) {
                    return Mono.error(new RuntimeException(
                        String.format("Error when refillBonusToUserForCollectedPuzzle %s %s", puzzleId, mobile)
                    ));
                  }
                  return Mono.just(mobile);
                })
                .then()
        );
  }

  private BonusGameCollection buildCollection(Puzzle puzzle, Map<Long, List<PuzzleItemWithSessionCreateDate>> itemsMap) {
    BonusGameCollection collection = new BonusGameCollection();
    collection.setPuzzleURL(puzzle.getUrl());
    collection.setPuzzleID(puzzle.getId());
    collection.setGameType(puzzle.getGameType().name());
    collection.setName(puzzle.getName());
    collection.setRarity(puzzle.getRarity());
    collection.setPrize(puzzle.getPrize());
    collection.setCollected(puzzle.getCollected());
    collection.setType(puzzle.getType());
    collection.setStatus(puzzle.getStatus());
    var items = itemsMap.get(puzzle.getId());
    if (Objects.nonNull(items)) {
      collection.setCreateDate(getCreationDate(items));
      collection.setPuzzleItems(items.stream()
          .map(item -> new BonusGameCollectionItem(item.getPuzzleId(), item.getUrl(), item.getPuzzleItemId()))
          .sorted(Comparator.comparing(BonusGameCollectionItem::getId))
          .collect(Collectors.toList()));
    }
    return collection;
  }

  private Date getCreationDate(List<PuzzleItemWithSessionCreateDate> puzzles) {
    if (Objects.nonNull(puzzles)) {
      return puzzles.stream()
          .filter(p -> Objects.nonNull(p.getSessionCreateDate()))
          .sorted(Comparator.comparing(PuzzleItemWithSessionCreateDate::getSessionCreateDate))
          .map(PuzzleItemWithSessionCreateDate::getSessionCreateDate)
          .findFirst().orElse(null);
    }
    return null;
  }

  private Mono<Integer> updateCollectedStatusFalseAndIncrementCollectedCount(Long userId, Long puzzleId) {
    return usersPuzzleRepository.updateCollectedStatusFalseAndIncrementCollectedCount(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when update collected user puzzle %s %s", userId, puzzleId))))
        .switchIfEmpty(Mono.error(
            new RuntimeException(String.format("Error when update collected user puzzle (empty) %s %s", userId, puzzleId))
        ));
  }

  private Mono<Void> saveUserPuzzleCollectedStatusTrue(Long userId, Long puzzleId) {
    return usersPuzzleRepository.save(UserPuzzle.buildCollectedUserPuzzle(userId, puzzleId))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save collected user puzzle %s %s", userId, puzzleId))));
  }

  private Mono<Void> saveUserPuzzle(Long userId, Long puzzleId, Instant exchangeDate) {
    return usersPuzzleRepository.save(UserPuzzle.buildUserPuzzle(userId, puzzleId, Boolean.FALSE, 1, exchangeDate))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save user puzzle %s %s", userId, puzzleId))));
  }

  private Mono<UserPuzzle> findByUserIdAndPuzzleId(Long userId, Long puzzleId) {
    return usersPuzzleRepository.findByUserIdAndPuzzleId(userId, puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(
                String.format("Error when findByUserIdAndPuzzleId %s %s %s", userId, puzzleId, e.getMessage()))));
  }

  private Mono<Puzzle> findPuzzleById(Long puzzleId) {
    return puzzleRepository.findById(puzzleId)
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find puzzle %s", puzzleId))));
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

}
