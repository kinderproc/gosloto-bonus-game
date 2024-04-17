package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface PuzzleRepository {
    Mono<Long> save(Puzzle puzzle);

    Mono<Puzzle> findById(Long id);

    Flux<Puzzle> findAll();
}
