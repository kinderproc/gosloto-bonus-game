package org.orglot.gosloto.bonus.games.service.strategy;

import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateResult;
import reactor.core.publisher.Mono;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

public interface LotteryGameCalculateWinCombinationStrategy<T> {

  Mono<NardsWinCalculateResult> calculate(@Valid @NotNull T data);

  BonusGameType getGameType();
}
