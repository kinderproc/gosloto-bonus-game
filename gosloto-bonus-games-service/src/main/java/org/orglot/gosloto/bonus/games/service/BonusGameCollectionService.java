package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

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

    public Flux<BonusGameCollection> getUserCollection(Long userId) {
        List<Puzzle> puzzles = puzzleRepository.findAll();
        List<PuzzleItemWithSessionCreateDate> puzzleItems = puzzleItemRepository.findAllByUserCompleted(userId);
        Map<Long, List<PuzzleItemWithSessionCreateDate>> itemsMap = puzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItemWithSessionCreateDate::getPuzzleId));

        return Flux.fromIterable(puzzles.stream().map(puzzle -> {
                    BonusGameCollection collection = new BonusGameCollection();
                    collection.setPuzzleURL(puzzle.getUrl());
                    collection.setPuzzleID(puzzle.getId());
                    collection.setGameType(puzzle.getGameType().name());
                    var items = itemsMap.get(puzzle.getId());
                    if (Objects.nonNull(items)) {
                        collection.setCreateDate(getCreationDate(items));
                        collection.setPuzzleItems(items.stream()
                                .map(item -> new BonusGameCollectionItem(item.getPuzzleItemId(), item.getUrl()))
                                .sorted(Comparator.comparing(BonusGameCollectionItem::getId))
                                .collect(Collectors.toList()));
                    }
                    return collection;
                })
                .sorted(Comparator.comparing((BonusGameCollection s) -> Objects.nonNull(s.getPuzzleItems()) ?
                                s.getPuzzleItems().size() : 0, Comparator.reverseOrder())
                        .thenComparing(BonusGameCollection::getPuzzleID, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList()));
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
