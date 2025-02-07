package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.PuzzleKey;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

import java.sql.Date;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleCollectionService {
  private static final String REFILL_DESCRIPTION = "collection_assemble";
  private final PurchaseService purchaseService;
  private final TransactionalOperator transactionalOperator;
  private final PuzzleService puzzleService;
  private final PuzzleItemService puzzleItemService;
  private final UserPuzzleService userPuzzleService;
  private final UserPuzzleItemService userPuzzleItemService;

  public Mono<List<BonusGameCollection>> getUserCollection(Long userId) {
    return puzzleItemService.findAllEnrichUser(userId)
        .map(puzzleItems -> puzzleItems.stream()
            .collect(Collectors.groupingBy(
                item -> new PuzzleKey(
                    item.getPuzzleId(),
                    item.getPuzzleName(),
                    item.getPuzzlePrize(),
                    item.getPuzzleType(),
                    item.getPuzzleGameType(),
                    item.getPuzzleRarity(),
                    item.getPuzzleUrl(),
                    item.getUserPuzzleCollected(),
                    item.getUserPuzzleCollectedCount()
                )
            ))
            .entrySet()
            .stream()
            .map(entry -> buildCollection(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparing((BonusGameCollection s) -> Objects.nonNull(s.getPuzzleItems()) ?
                    s.getPuzzleItems().size() : 0, Comparator.reverseOrder())
                .thenComparing(BonusGameCollection::getPuzzleID,
                    Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.toList()));
  }

  public Mono<Void> collectAndRefillBonusTransactional(Long userId, Long puzzleId, String mobile) {
    return transactionalOperator.execute(tx -> collectAndRefillBonus(userId, puzzleId, mobile))
        .single()
        .doOnError(error -> log.error("Error when collectAndRefillBonus: userId {}, puzzleId {}, error {}", userId, puzzleId, error));
  }

  public Mono<Boolean> checkCollectedPuzzleItemsAndCreateUserPuzzleCollectedIfNeeded(Long userId, Long puzzleId) {
    return userPuzzleItemService.isCollectedUserPuzzle(userId, puzzleId)
        .flatMap(isCollected -> {
          if (isCollected) {
            return userPuzzleService.saveUserPuzzle(userId, puzzleId, Instant.now()).then(Mono.just(Boolean.TRUE));
          }
          return Mono.just(Boolean.FALSE);
        });
  }

  public Mono<Boolean> checkCollectedByUserIdAndUpdateCollectedIfNeeded(Long userId, Long puzzleId) {
    return userPuzzleItemService.isCollectedUserPuzzle(userId, puzzleId)
        .flatMap(isCollected -> {
          if (isCollected) {
            return userPuzzleService.saveOrUpdateUserPuzzleCollectedStatusTrue(userId, puzzleId)
                .then(Mono.just(Boolean.TRUE));
          }
          return Mono.just(Boolean.FALSE);
        });
  }

  public Mono<Void> collectAndRefillBonus(Long userId, Long puzzleId, String mobile) {
    return userPuzzleService.findUserPuzzle(userId, puzzleId)
        .flatMap(this::checkCollectedUserPuzzle)
        .switchIfEmpty(checkCollectedPuzzleItemsAndCreateUserPuzzleCollectedIfNeeded(userId, puzzleId))
        .flatMap(isCollected -> isCollected ?
            userPuzzleItemService.deleteUserPuzzleItems(userId, puzzleId).then(refillBonusToUserForCollectedPuzzle(puzzleId, mobile)) :
            Mono.empty().then()
        );
  }

  private Mono<Void> refillBonusToUserForCollectedPuzzle(Long puzzleId, String mobile) {
    return puzzleService.findPuzzleById(puzzleId)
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

  private Mono<Boolean> checkCollectedUserPuzzle(UserPuzzle userPuzzle) {
    return userPuzzle.getCollected() ?
        userPuzzleService.updateCollectedStatusFalseAndIncrementCollectedCount(userPuzzle.getUserId(), userPuzzle.getPuzzleId())
            .thenReturn(true) :
        Mono.fromRunnable(
                () -> log.warn("This puzzle {} not collected for user {}", userPuzzle.getPuzzleId(), userPuzzle.getUserId())
            )
            .thenReturn(false);
  }

  private BonusGameCollection buildCollection(PuzzleKey puzzle, List<PuzzleItemWithSessionCreateDate> items) {
    BonusGameCollection collection = new BonusGameCollection();
    collection.setPuzzleURL(puzzle.getPuzzleUrl());
    collection.setPuzzleID(puzzle.getPuzzleId());
    collection.setGameType(puzzle.getPuzzleGameType());
    collection.setName(puzzle.getPuzzleName());
    collection.setRarity(puzzle.getPuzzleRarity());
    collection.setPrize(puzzle.getPuzzlePrize());
    collection.setCollected(puzzle.getUserPuzzleCollectedCount());
    collection.setType(puzzle.getPuzzleType());
    collection.setStatus(puzzle.getUserPuzzleCollected());
    if (Objects.nonNull(items)) {
      collection.setCreateDate(getCreationDate(items));
      collection.setPuzzleItems(items.stream()
          .map(item -> new BonusGameCollectionItem(item.getPuzzleId(), item.getUrl(), item.getPosition()))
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

}
