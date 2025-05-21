package org.orglot.gosloto.bonus.games.repo;

import reactor.core.publisher.Mono;

public interface PuzzleRepository {

    Mono<Integer> findById(Long id);
}
