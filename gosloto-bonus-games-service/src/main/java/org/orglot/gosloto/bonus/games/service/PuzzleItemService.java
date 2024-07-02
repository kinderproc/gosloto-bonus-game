package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {

    private final PuzzleItemRepository puzzleItemRepository;

    public Mono<PuzzleItem> getRandomNotUsed(Long userId) {
        return puzzleItemRepository.findAllByUserNotUsed(userId)
                .flatMap(possiblePuzzleItems -> {
                    var puzzleItemList = new ArrayList<>(possiblePuzzleItems);
                    Collections.shuffle(puzzleItemList);
                    var possiblePuzzleItem = possiblePuzzleItems.stream().findFirst();
                    return possiblePuzzleItem.map(Mono::just).orElseGet(Mono::empty);
                });
    }
}
