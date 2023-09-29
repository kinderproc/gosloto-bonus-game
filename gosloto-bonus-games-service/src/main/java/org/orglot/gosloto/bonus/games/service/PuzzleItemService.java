package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {
    public static final Integer ITEMS_SIZE = 25;
    public static final Integer PUZZLE_SIZE = 3;

    private final PuzzleItemRepository puzzleItemRepository;

    public List<PuzzleItem> findByIds(List<String> ids) {
        return puzzleItemRepository.findByIdIn(ids);
    }

    public PuzzleItem findById(String id) {
        return puzzleItemRepository.findById(id);
    }

    public List<PuzzleItem> getItemsForScale(Long userId, Game game, int size) {
        var possiblePuzzleItems = puzzleItemRepository.findAllByUserNotUsed(userId, game);

        List<List<PuzzleItem>> possibleItems = possiblePuzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItem::getPuzzleId)).values()
                .stream()
                .sorted(Comparator.comparing(List::size))
                .limit(PUZZLE_SIZE)
                .toList();

        List<PuzzleItem> itemsForScale = new ArrayList<>();
        List<PuzzleItem> notUsed = null;
        if (possibleItems.size() > 0) {
            for (int i = 0; i < size; i++) {
                if (possibleItems.size() > i) {
                    PuzzleItem item = possibleItems.get(i).get(new Random().nextInt(possibleItems.get(i).size()));
                    possibleItems.get(i).remove(item);
                    itemsForScale.add(item);
                } else {
                    if (notUsed == null) {
                        notUsed = possibleItems.stream().flatMap(Collection::stream).collect(Collectors.toList());
                    }
                    if (notUsed.size() > 0) {
                        PuzzleItem item = notUsed.get(new Random().nextInt(notUsed.size()));
                        notUsed.remove(item);
                        itemsForScale.add(item);
                    }
                }
            }
        }
        return itemsForScale;
    }
}
