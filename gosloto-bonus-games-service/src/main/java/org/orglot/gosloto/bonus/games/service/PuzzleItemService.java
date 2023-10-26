package org.orglot.gosloto.bonus.games.service;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PuzzleItemService {
    public static final Integer ITEMS_SIZE = 25;
    public static final Integer PUZZLE_SIZE = 3;

    private final Map<String, Integer> NOMINAL_MAP = new LinkedHashMap<>();

    private final PuzzleItemRepository puzzleItemRepository;

    public PuzzleItemService(PuzzleItemRepository puzzleItemRepository) {
        NOMINAL_MAP.put("7,8,9,12,13", 3);
        NOMINAL_MAP.put("14,17,18,19", 9);
        NOMINAL_MAP.put("2,3,4,6,10,11,15,16,20,22,23,24", 30);
        NOMINAL_MAP.put("1,5,21,25", 90);
        this.puzzleItemRepository = puzzleItemRepository;
    }

    public PuzzleItem findById(String id) {
        return puzzleItemRepository.findById(id);
    }

    public List<PuzzleItem> getItemsForScale(Long userId, Game game, int size) {
        var possiblePuzzleItems = puzzleItemRepository.findAllByUserNotUsed(userId, game);

        List<List<PuzzleItem>> possibleItems = possiblePuzzleItems.stream()
                .collect(Collectors.groupingBy(PuzzleItem::getPuzzleId))
                .values()
                .stream()
                .peek(list -> list.sort(Comparator.comparingInt(puzzleItem -> {
                    var puzzleItemId = puzzleItem.getPuzzleItemId();
                    var id = Integer.parseInt(puzzleItemId.split("_")[1]);
                    if (id != -1) {
                        return id;
                    }
                    return 0;
                })))
                .toList();

        List<PuzzleItem> otherItems = possibleItems.stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toList());

        List<PuzzleItem> puzzleItems = new ArrayList<>();
        List<PuzzleItem> notUsed = new ArrayList<>();
        int j = 1;
        for (int i = 0; i < size; i++) {
            if (possibleItems.size() > i) {
                PuzzleItem item = getRandomPuzzleItemsId(possibleItems.get(i), i);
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

    /**
     * Создает лист с номерами рандомных пазлов для каждой позиции бонусной игры.
     */
    private PuzzleItem getRandomPuzzleItemsId(List<PuzzleItem> puzzleItems, int i) {
        var random = new Random();
        return NOMINAL_MAP.keySet()
                .stream()
                .skip(i)
                .findFirst()
                .map(k -> {
                    var strings = Arrays.asList(k.split(","));
                    var items = puzzleItems.stream()
                            .filter(puzzleItem -> strings.contains(puzzleItem.getPuzzleItemId()
                                    .split("_")[1]))
                            .toList();
                    var randomIndex = random.nextInt(items.size());
                    return items.get(randomIndex);
                }).orElse(null);
    }
}
