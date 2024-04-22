package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PuzzleItemRepository {

    List<PuzzleItem> findAllByUserNotUsed(Long scalePosition, Game game);

    List<PuzzleItem> findAllByUserNotUsed(Long userId);

    PuzzleItem findById(String id);

    List<PuzzleItemWithSessionCreateDate> findAllByUserCompleted(Long userId);

    void save(PuzzleItem puzzleItem);
}
