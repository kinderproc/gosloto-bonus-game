package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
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

    public PuzzleItem findById(String id) {
        return puzzleItemRepository.findById(id);
    }

    public List<PuzzleItem> getItemsForScale(Long userId, Game game, int size) {
        var possiblePuzzleItems = puzzleItemRepository.findAllByUserNotUsed(userId, game);

        List<List<PuzzleItem>> possibleItems = possiblePuzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItem::getPuzzleId)).values()
                .stream()
                .toList();

        List<PuzzleItem> limitItems = possibleItems.stream().limit(PUZZLE_SIZE).flatMap(Collection::stream).collect(Collectors.toList());
        List<PuzzleItem> otherItems = possibleItems.stream().skip(PUZZLE_SIZE).flatMap(Collection::stream).collect(Collectors.toList());

        // Выбираем или из 3 пазлов если хватает айтемов или из большего кол-ва
        List<PuzzleItem> puzzleItems = new ArrayList<>();
        List<PuzzleItem> notUsed = new ArrayList<>();
        int j = 1;
        for (int i = 0; i < size; i++) {
            if (possibleItems.size() > i && PUZZLE_SIZE > i) {
                PuzzleItem item = possibleItems.get(i).get(new Random().nextInt(possibleItems.get(i).size()));
                puzzleItems.add(item);
                possibleItems.get(i).remove(item);
                notUsed.addAll(possibleItems.get(i));
            } else {
                if (notUsed.size() > 0) {
                    PuzzleItem item = notUsed.get(new Random().nextInt(notUsed.size()));
                    puzzleItems.add(item);
                    notUsed.remove(item);
                } else {
                    if (otherItems.size() > 0) {
                        PuzzleItem item = otherItems.get(new Random().nextInt(otherItems.size()));
                        puzzleItems.add(item);
                        otherItems.remove(item);
                    }
                }
            }
        }
        return puzzleItems;
    }
}
