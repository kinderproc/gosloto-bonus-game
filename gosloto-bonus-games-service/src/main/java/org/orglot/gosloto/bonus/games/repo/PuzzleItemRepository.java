package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface PuzzleItemRepository {

  Mono<PuzzleItem> findRandomByUserNotUsed(Long userId, Long rarityId);

  Flux<PuzzleItemWithSessionCreateDate> findAllEnrichUser(Long userId, String rarityType);
}
