package org.orglot.gosloto.bonus.games.client.operations.main;

import org.orglot.bonus.games.model.puzzle.PuzzleItemRequest;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PuzzleItemsOperations {

  Mono<Void> savePuzzleItems(Long puzzleId, java.util.List<PuzzleItemRequest> items);

  Mono<Long> create(PuzzleItem item);

  Flux<PuzzleItem> getItems(Long puzzleId);

  Mono<Long> updatePuzzleItems(Long puzzleId, List<PuzzleItemRequest> items);

  Mono<Long> updateById(PuzzleItem item);

  Mono<PuzzleItem> getById(Long id);

}
