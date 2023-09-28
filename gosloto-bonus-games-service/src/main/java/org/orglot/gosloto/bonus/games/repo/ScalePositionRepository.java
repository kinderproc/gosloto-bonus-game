package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScalePositionRepository {

    List<ScalePosition> findByGameType(Game gameType);

    ScalePosition findById(Long id);

    int save(ScalePosition scalePosition);

    ScalePosition findByPuzzleItemId(String puzzleItemId);
}
