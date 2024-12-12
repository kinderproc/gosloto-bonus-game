package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PuzzleRepository {
    Mono<Long> save(Puzzle puzzle);

    Mono<Puzzle> findById(Long id);

    Mono<List<Puzzle>> findAll();

    Mono<List<Puzzle>> findAllByUserId(Long userId);
}
