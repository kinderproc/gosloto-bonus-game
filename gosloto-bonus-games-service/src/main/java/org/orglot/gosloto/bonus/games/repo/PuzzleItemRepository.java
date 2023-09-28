package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PuzzleItemRepository {

    List<PuzzleItem> findByScalePositionIdAndExcludePuzzleItemIds(Long scalePosition, List<String> puzzleItemIds);

    PuzzleItem findById(String id);

    List<PuzzleItem> findByIds(List<String> ids);

    List<PuzzleItemWithSessionCreateDate> findAllByUserCompleted(Long userId);

    void save(PuzzleItem puzzleItem);
}
