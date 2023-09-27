package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;

public interface PuzzleRepository {
    Long save(Puzzle puzzle);

    Puzzle findById(Long id);
}
