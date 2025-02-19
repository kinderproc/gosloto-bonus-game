package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PuzzleRepository {

    Mono<Puzzle> findById(Long id);

    Flux<Puzzle> findAllByRarityCollected();
}
