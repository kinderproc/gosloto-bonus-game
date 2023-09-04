package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PuzzleItemRepository {

    List<PuzzleItem> findByScalePositionIdAndExcludePuzzleItemIds(Long scalePosition, List<Long> puzzleItemIds);

    List<PuzzleItem> findByIds(List<Long> ids);

    PuzzleItem findById(Long id);
}
