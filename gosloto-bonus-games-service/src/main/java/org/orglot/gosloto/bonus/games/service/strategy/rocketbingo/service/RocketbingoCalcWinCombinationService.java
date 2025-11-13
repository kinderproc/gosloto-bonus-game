package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryCombinedWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.RocketbingoCalculateWinCombinationProcessor;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.enums.RocketbingoTypes;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCalculateResult;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCombinationCalculateData;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@Validated
@RequiredArgsConstructor
@SuppressWarnings("LineLength")
public class RocketbingoCalcWinCombinationService implements
    LotteryGameCalculateWinCombinationService<RocketbingoWinCombinationCalculateData, RocketbingoWinCalculateResult>,
    LotteryCombinedWinCombinationService<RocketbingoWinCombinationCalculateData, RocketbingoWinCalculateResult> {

  private final RocketbingoCalculateWinCombinationProcessor combinationProcessor;

  /**
   * Метод берет полученную случайным образом категорию приза и определяет победил ли пользователь исходя из ее типа, исходя из этого понимаем получит ли пользователь награду
   * в процессоре определяется выигрышная комбинация, а полученная награда умножается на входной множитель
   */
  @Override
  public Mono<RocketbingoWinCalculateResult> calculate(RocketbingoWinCombinationCalculateData data) {
    var type = RocketbingoTypes.valueOf(data.getPrizeSubType().name());
    boolean isWin = type != RocketbingoTypes.WITHOUT;
    List<Integer> winComb = combinationProcessor.calculate(data.getPlayed(), type);

    int combPrize = isWin ? Optional.ofNullable(data.getReward()).map(Reward::getValue).orElse(0) : 0;
    var multiplier = Optional.ofNullable(data.getMultiplier()).orElse(1.0);
    var totalPrize = (int) Math.round(combPrize * multiplier);
    var result = new RocketbingoWinCalculateResult()
        .setWinCombination(winComb)
        .setPrize(totalPrize);

    return Mono.just(result);
  }

  /**
   * Метод для генерации одной выигрышной комбинации для нескольких бонусных лотерейных билетов
   */
  @Override
  public Mono<List<RocketbingoWinCalculateResult>> calculateCombined(List<RocketbingoWinCombinationCalculateData> dataList) {
    List<List<Integer>> playerCombinations = dataList.stream()
        .map(RocketbingoWinCombinationCalculateData::getPlayed)
        .toList();
    List<RocketbingoTypes> types = dataList.stream()
        .map(data -> RocketbingoTypes.valueOf(data.getPrizeSubType().name()))
        .toList();
    List<Integer> calculateCombined = combinationProcessor.calculateCombined(playerCombinations, types);
    List<RocketbingoWinCalculateResult> results = new ArrayList<>();
    for (RocketbingoWinCombinationCalculateData data : dataList) {
      var type = RocketbingoTypes.valueOf(data.getPrizeSubType().name());
      boolean isWin = type != RocketbingoTypes.WITHOUT;
      int combPrize = isWin ? Optional.ofNullable(data.getReward()).map(Reward::getValue).orElse(0) : 0;
      var multiplier = Optional.ofNullable(data.getMultiplier()).orElse(1.0);
      var totalPrize = (int) Math.round(combPrize * multiplier);
      var result = new RocketbingoWinCalculateResult()
          .setWinCombination(calculateCombined)
          .setPrize(totalPrize);
      results.add(result);
    }

    return Mono.just(results);
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.BINGOLUKOMORIE;
  }
}
