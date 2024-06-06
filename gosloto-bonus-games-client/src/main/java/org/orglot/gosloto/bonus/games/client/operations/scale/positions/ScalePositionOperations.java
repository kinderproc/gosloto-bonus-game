package org.orglot.gosloto.bonus.games.client.operations.scale.positions;

import lombok.NonNull;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import reactor.core.publisher.Mono;

public interface ScalePositionOperations {

    Mono<ScalePositionsEnrichedPuzzleItem> getScalePositionsEnrichedPuzzleItem(@NonNull String gameType, long userId);

    Mono<AllScalePositionsEnrichedPuzzleItem> getAllScalePositionsEnrichedPuzzleItem(long userId);
}
