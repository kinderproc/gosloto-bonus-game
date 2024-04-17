package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Repository
public interface ScalePositionRepository {

    Mono<List<ScalePosition>> findByGameType(Game gameType);

    Mono<ScalePosition> findById(Long id);

    Mono<ScalePosition> findByGameTypeAndPrice(String gameType, Integer price);

    Mono<Integer> save(ScalePosition scalePosition);
}
