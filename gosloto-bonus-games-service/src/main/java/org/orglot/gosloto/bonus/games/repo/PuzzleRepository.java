package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;

import java.util.List;
import java.util.Set;

public interface PuzzleRepository {
    Long save(Puzzle puzzle);

    Puzzle findById(Long id);

    List<Puzzle> findByIds(Set<Long> ids);

    List<Puzzle> findAll();
}
