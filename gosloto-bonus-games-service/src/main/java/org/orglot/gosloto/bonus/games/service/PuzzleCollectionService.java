package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.sql.Date;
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
        return Mono.zip(puzzleRepository.findAll(), puzzleItemRepository.findAllByUserCompleted(userId))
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
        return existCollected(userId, puzzleId)
            .flatMap(isExistCollected -> {
                if (isExistCollected) {
                    return updateCollectedStatusFalseAndIncrementCollectedCount(userId, puzzleId)
                        .flatMap(r -> refillBonusToUserForCollectedPuzzle(puzzleId, mobile));
                }
                log.warn("Collected puzzle {} not exist for user {}", puzzleId, userId);
                return Mono.empty();
            });
    }

    private Mono<Void> refillBonusToUserForCollectedPuzzle(Long puzzleId, String mobile) {
        return findPuzzleById(puzzleId)
            .flatMap(puzzle ->
                Mono.fromCallable(() -> purchaseService.refillBonus(Objects.nonNull(puzzle.getPrize()) ? puzzle.getPrize() : 0,
                    BonusRefillReason.ZBONUS_SHOP.name(), mobile, UUID.randomUUID(), null, REFILL_DESCRIPTION))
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
        var items = itemsMap.get(puzzle.getId());
        if (Objects.nonNull(items)) {
            collection.setCreateDate(getCreationDate(items));
            collection.setPuzzleItems(items.stream()
                    .map(item -> new BonusGameCollectionItem(item.getPuzzleId() + "_" + item.getPuzzleItemId(), item.getUrl()))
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

    private Mono<Void> updateCollectedStatusFalseAndIncrementCollectedCount(Long userId, Long puzzleId) {
        return usersPuzzleRepository.updateCollectedStatusFalseAndIncrementCollectedCount(userId, puzzleId)
            .onErrorResume(e ->
                Mono.error(new RuntimeException(String.format("Error when update collected user puzzle %s %s", userId, puzzleId))))
            .switchIfEmpty(Mono.error(
                new RuntimeException(String.format("Error when update collected user puzzle (empty) %s %s", userId, puzzleId))
            ));
    }

    private Mono<Boolean> existCollected(Long userId, Long puzzleId) {
        return usersPuzzleRepository.existCollected(userId, puzzleId)
            .defaultIfEmpty(Boolean.FALSE)
            .onErrorResume(e ->
                Mono.error(new RuntimeException(String.format("Error when check exist collected user puzzle %s %s", userId, puzzleId))));
    }

    private Mono<Puzzle> findPuzzleById(Long puzzleId) {
        return puzzleRepository.findById(puzzleId)
            .onErrorResume(e ->
                Mono.error(new RuntimeException(String.format("Error when find puzzle %s", puzzleId))));
    }
}
