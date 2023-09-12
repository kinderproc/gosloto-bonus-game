package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleItemService {

    private final PuzzleItemRepository puzzleItemRepository;

    public List<PuzzleItem> findByIds(List<String> ids) {
        return puzzleItemRepository.findByIds(ids);
    }

    public List<PuzzleItem> findByScalePositionIdAndExcludePuzzleItemIds(Long scalePosition, List<String> puzzleItemIds) {
        return puzzleItemRepository.findByScalePositionIdAndExcludePuzzleItemIds(scalePosition, puzzleItemIds);
    }

    public PuzzleItem findById(String id) {
        return puzzleItemRepository.findById(id);
    }
}
