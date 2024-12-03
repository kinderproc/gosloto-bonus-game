package org.orglot.gosloto.bonus.games.client.operations.main;

import reactor.core.publisher.Mono;

public interface PuzzleCollectionOperations {

  Mono<Void> collectPuzzleAndRefillBonusToUser(long userId, long puzzleId, String mobile);
}
