package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import reactor.core.publisher.Mono;

public interface VisualisationUserGameRepository {

  Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType);

  Mono<Boolean> existsByUserIdAndDrawId(Long userId, Long drawId);

  Mono<Void> save(VisualisationUserGameEntity entity);

  Mono<Void> updateStatus(Long id, String status);
}
