package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.properties.NominalProperties;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {
    public static final Integer ITEMS_SIZE = 25;
    public static final Integer PUZZLE_SIZE = 3;

    private final PuzzleItemRepository puzzleItemRepository;
    private final NominalProperties nominalProperties;

    public PuzzleItem findById(String id) {
        return puzzleItemRepository.findById(id);
    }

    public List<PuzzleItem> getItemsForScale(Long userId, Game game, int size) {
        var possiblePuzzleItems = puzzleItemRepository.findAllByUserNotUsed(userId, game);

        /*
        Получает доступные пазлики с группировной по ip в полученной мапе. Все листы пазлов отсортированы по
        возрастанию пазликов(1-ый, 2-ой и тд)
         */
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
                .collect(Collectors.toList());

        List<PuzzleItem> otherItems = possibleItems.stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toList());

        List<PuzzleItem> puzzleItems = new ArrayList<>();
        List<PuzzleItem> notUsed = new ArrayList<>();
        int j = 1;
        for (int i = 0; i < size; i++) {
            if (possibleItems.size() > i) {
                int finalI = i;
                /*
                перемешивает лист грпуппированных пазлов и пытается найти для каждой позиции хотя бы 1 пазл который не куплен
                 */
                Collections.shuffle(possibleItems);
                var puzzleItem = possibleItems.stream()
                        .map(item -> getRandomPuzzleItemsId(item, finalI))
                        .filter(Objects::nonNull)
                        .findFirst().orElse(null);
                puzzleItems.add(puzzleItem);
                possibleItems.get(i).remove(puzzleItem);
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
        return nominalProperties.getNominal().keySet()
                .stream()
                .skip(i)
                .findFirst()
                .map(k -> {
                    var strings = Arrays.asList(k.split("-"));
                    var items = puzzleItems.stream()
                            .filter(puzzleItem -> strings.contains(puzzleItem.getPuzzleItemId()
                                    .split("_")[1]))
                            .toList();
                    if (items.size() == 0) {
                        return null;
                    }
                    var randomIndex = random.nextInt(items.size());
                    return items.get(randomIndex);
                }).orElse(null);
    }
}
