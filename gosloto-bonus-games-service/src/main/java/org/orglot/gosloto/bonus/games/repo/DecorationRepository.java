package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.repo.impl.DecorationRepositoryImpl;
import reactor.core.publisher.Flux;

public interface DecorationRepository {

    Flux<DecorationRepositoryImpl.DecorationRow> loadAll();
}
