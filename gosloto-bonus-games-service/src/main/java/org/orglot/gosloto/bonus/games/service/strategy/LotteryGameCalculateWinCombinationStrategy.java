package org.orglot.gosloto.bonus.games.service.strategy;

import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateResult;
import reactor.core.publisher.Mono;

public interface LotteryGameCalculateWinCombinationStrategy {

  <T> Mono<NardsWinCalculateResult> calculate(T calculateData);

  BonusGameType getGameType();
}
