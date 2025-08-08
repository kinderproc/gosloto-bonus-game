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

  Mono<Long> create(Long puzzleId, Integer puzzleItemId, String url);

  Flux<PuzzleItem> getItems(Long puzzleId);

  Mono<Integer> update(Long puzzleId, Integer position, String url);

  Mono<Long> updateById(PuzzleItem puzzleItem);

  Mono<PuzzleItem> getById(Long id);

}
