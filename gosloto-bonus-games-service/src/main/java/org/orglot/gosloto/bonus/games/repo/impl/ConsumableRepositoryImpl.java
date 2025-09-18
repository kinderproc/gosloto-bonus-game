package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.gosloto.bonus.games.repo.ConsumableRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
@Slf4j
@RequiredArgsConstructor
public class ConsumableRepositoryImpl implements ConsumableRepository {

    private final DatabaseClient databaseClient;

    @Override
    public Flux<Consumable> findConsumables(long userId, String gameType) {
        return Flux.empty();
    }
}
