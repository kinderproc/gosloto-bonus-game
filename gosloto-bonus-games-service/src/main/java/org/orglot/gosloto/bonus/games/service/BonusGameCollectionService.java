package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.sql.Date;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BonusGameCollectionService {
    private final PuzzleRepository puzzleRepository;
    private final PuzzleItemRepository puzzleItemRepository;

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
}
