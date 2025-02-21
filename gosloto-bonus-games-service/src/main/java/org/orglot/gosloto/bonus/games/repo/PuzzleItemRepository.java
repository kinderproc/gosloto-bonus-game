package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface PuzzleItemRepository {

    Mono<Integer> save(PuzzleItem puzzleItem);

    Mono<PuzzleItem> findRandomByUserNotUsed(Long userId);

    Flux<PuzzleItemWithSessionCreateDate> findAllEnrichUser(Long userId, String rarityType);
}
