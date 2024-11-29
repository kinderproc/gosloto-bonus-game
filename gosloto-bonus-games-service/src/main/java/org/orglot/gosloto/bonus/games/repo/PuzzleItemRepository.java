package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.List;

@Repository
public interface PuzzleItemRepository {

    Mono<List<PuzzleItem>> findAllByUserNotUsed(Long userId);

    Mono<List<PuzzleItemWithSessionCreateDate>> findAllByUserCompleted(Long userId);

    Mono<Void> save(PuzzleItem puzzleItem);

    Mono<Boolean> isCollectedByUser(Long userId, Long puzzleId);
}
