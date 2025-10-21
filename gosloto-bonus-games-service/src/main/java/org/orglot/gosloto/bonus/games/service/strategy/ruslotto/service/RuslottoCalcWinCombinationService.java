package org.orglot.gosloto.bonus.games.service.strategy.ruslotto.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.NotImplementedException;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.ruslotto.RuslottoCalculateWinCombinationProcessor;
import org.orglot.gosloto.bonus.games.service.strategy.ruslotto.enums.RuslottoTypes;
import org.orglot.gosloto.bonus.games.service.strategy.ruslotto.model.RuslottoWinCalculateResult;
import org.orglot.gosloto.bonus.games.service.strategy.ruslotto.model.RuslottoWinCombinationCalculateData;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@Component
@Validated
@RequiredArgsConstructor
public class RuslottoCalcWinCombinationService implements
    LotteryGameCalculateWinCombinationService<RuslottoWinCombinationCalculateData, RuslottoWinCalculateResult> {

  private final RuslottoCalculateWinCombinationProcessor combinationProcessor;

  /**
   * Метод берет полученную случайным образом категорию приза и определяет победил ли пользователь исходя из ее типа,
   * исходя из этого понимаем получит ли пользователь награду
   * в процессоре определяется выигрышная комбинация, а полученная награда умножается на входной множитель
   */
  @Override
  public Mono<RuslottoWinCalculateResult> calculate(RuslottoWinCombinationCalculateData data) {
    var type = RuslottoTypes.valueOf(data.getPrizeSubType().name());
    boolean isWin = type != RuslottoTypes.WITHOUT_WIN;
    List<Integer> winComb = combinationProcessor.calculate(data.getPlayed(), type);

    int combPrize = isWin ? Optional.ofNullable(data.getReward()).map(Reward::getValue).orElse(0) : 0;
    int totalPrize = Optional.ofNullable(data.getMultiplier())
        .map(m -> combPrize * m)
        .orElse(combPrize);
    var result = new RuslottoWinCalculateResult()
        .setWinCombination(winComb)
        .setPrize(totalPrize);
    return Mono.just(result);
  }

  @Override
  public Mono<List<RuslottoWinCalculateResult>> calculateCombined(List<RuslottoWinCombinationCalculateData> data) {
    throw new NotImplementedException("not implemented for ruslotto");
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.GUESSBARREL;
  }
}
