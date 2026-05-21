package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.GuessBarrelWinCalculator;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.model.GuessBarrelWinCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.model.GuessBarrelWinCalculateResult;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Component
@Validated
@RequiredArgsConstructor
public class GuessBarrelSoftCalcWinCombinationService implements
    LotteryGameCalculateWinCombinationService<GuessBarrelWinCalculateData, GuessBarrelWinCalculateResult> {

  private final RewardService rewardService;
  private final GuessBarrelWinCalculator winCalculator;

  @Override
  public Mono<GuessBarrelWinCalculateResult> calculate(GuessBarrelWinCalculateData data) {
    if (!data.isWin()) {
      return Mono.just(new GuessBarrelWinCalculateResult()
          .setPrize(0)
          .setGeneratedNumber(data.getGeneratedNumber())
      );
    }
    return rewardService.getRewardByPrizeSubType(data.getRewardRandomId(), data.getPrizeSubType())
        .flatMap(reward -> rewardService.getRandomRewardByRandomId(reward.getId()))
        .map(reward -> {
          long baseAmount = Optional.ofNullable(reward.getValue()).orElse(0L);
          var total = winCalculator.calculateWinAmount(data.getMultiplier(), baseAmount);
          return new GuessBarrelWinCalculateResult()
              .setPrize(total)
              .setGeneratedNumber(data.getGeneratedNumber());
        });
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.RUSLOTTODRAWING_SOFT;
  }
}
