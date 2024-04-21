package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.List;

@Repository
public interface PuzzleItemRepository {

    Mono<List<PuzzleItem>> findAllByUserNotUsed(Long scalePosition, Game game);

    Mono<List<PuzzleItem>> findAllByUserNotUsed(Long userId);

    Mono<PuzzleItem> findById(String id);

    Mono<List<PuzzleItemWithSessionCreateDate>> findAllByUserCompleted(Long userId);

    Mono<Void> save(PuzzleItem puzzleItem);
}
