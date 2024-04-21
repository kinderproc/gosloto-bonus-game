package org.orglot.gosloto.bonus.games.service;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PuzzleItemService {

    private final PuzzleItemRepository puzzleItemRepository;
    private final Map<Integer, List<Integer>> priceToPuzzleItems = new HashMap<>();

    public PuzzleItemService(PuzzleItemRepository puzzleItemRepository, GameConfigProperties gameConfigProperties) {
        this.puzzleItemRepository = puzzleItemRepository;

        gameConfigProperties.getNominal().forEach((key, value) -> priceToPuzzleItems.put(value, Arrays.stream(key.split("-"))
                .map(Integer::valueOf).collect(Collectors.toList())));
    }

    public Mono<Map<Integer, PuzzleItem>> getItemsForScale(Long userId, Game game) {
        return puzzleItemRepository.findAllByUserNotUsed(userId, game)
                .map(possiblePuzzleItems -> {
                    var puzzleItemList = new ArrayList<>(possiblePuzzleItems);
                    Collections.shuffle(puzzleItemList);
                    Map<Integer, PuzzleItem> puzzleItems = new HashMap<>();
                    priceToPuzzleItems.forEach((key, value) -> {
                        possiblePuzzleItems.stream()
                                .filter(p -> value.contains(Integer.valueOf(p.getPuzzleItemId().split("_")[1])))
                                .findFirst().ifPresent(puzzleItem -> puzzleItems.put(key, puzzleItem));
                    });
                    return puzzleItems;
                });
    }

    public PuzzleItem getRandomNotUsed(Long userId, Game game) {
        var possiblePuzzleItems = new ArrayList<>(puzzleItemRepository.findAllByUserNotUsed(userId, game));
        Collections.shuffle(possiblePuzzleItems);
        return possiblePuzzleItems.stream().findFirst().orElse(null);
    }

    public PuzzleItem getRandomNotUsed(Long userId) {
        var possiblePuzzleItems = new ArrayList<>(puzzleItemRepository.findAllByUserNotUsed(userId));
        Collections.shuffle(possiblePuzzleItems);
        return possiblePuzzleItems.stream().findFirst().orElse(null);
    }
}
