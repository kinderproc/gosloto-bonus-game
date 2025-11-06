package org.orglot.gosloto.bonus.games.service.strategy;

import reactor.core.publisher.Mono;

import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;

public interface LotteryCombinedWinCombinationService<T, R> {

    Mono<List<R>> calculateCombined(@Valid @NotNull List<T> data);

}
