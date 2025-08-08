package org.orglot.gosloto.bonus.games.client.operations.main;

import org.orglot.bonus.games.model.filter.puzzle.PuzzleFilter;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PuzzleOperations {

  Flux<Puzzle> search(PuzzleFilter filter);

  Mono<Puzzle> getPuzzle(long puzzleId);

  Mono<Long> save(PuzzleRequest request);

  Mono<Integer> update(long puzzleId, PuzzleRequest request);

  Mono<Long> updatePuzzleById(Puzzle puzzle);

}
