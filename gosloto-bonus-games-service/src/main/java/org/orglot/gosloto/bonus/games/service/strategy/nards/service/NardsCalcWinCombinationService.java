package org.orglot.gosloto.bonus.games.service.strategy.nards.service;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.service.strategy.LotteryGameCalculateWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.nards.NardsCalculateWinCombinationProcessor;
import org.orglot.gosloto.bonus.games.service.strategy.nards.mapper.NardsWinCombinationMapper;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsRewardCombinationData;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsRewardParityData;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.NardsWinCalculateResult;
import org.orglot.gosloto.bonus.games.service.strategy.nards.model.ParityType;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;

import static org.orglot.bonus.games.model.response.PrizeType.BONUS;
import static org.orglot.gosloto.bonus.games.service.strategy.nards.model.ParityType.UNKNOWN;

@Component
@Validated
@RequiredArgsConstructor
@SuppressWarnings("LineLength")
public class NardsCalcWinCombinationService implements LotteryGameCalculateWinCombinationService<NardsWinCalculateData, NardsWinCalculateResult> {
  private static final int GAME_DIGIT_COUNT = 8;

  private final NardsCalculateWinCombinationProcessor nardsCalculateWinCombinationProcessor;

  @Override
  public Mono<NardsWinCalculateResult> calculate(@Valid @NotNull NardsWinCalculateData data) {
    final boolean hasCombination = data.getCombination() != null && data.getCombination().size() == GAME_DIGIT_COUNT;
    final boolean hasParity = data.getParity() != null && data.getParity() != UNKNOWN;
    List<Integer> winComb = nardsCalculateWinCombinationProcessor.calculate(
        NardsWinCombinationMapper.MAPPER.toNardsWinCombinationCalculateData(data)
    );
    ParityType parity = calculateParity(winComb.subList(0, winComb.size() - 1));

    Mono<Integer> t1 = Mono.justOrEmpty(data.getCombinationData())
        .filter(r -> hasCombination)
        .filter(r -> BONUS == r.getType())
        .mapNotNull(NardsRewardCombinationData::getPrize)
        .defaultIfEmpty(0);
    Mono<Integer> t2 = Mono.justOrEmpty(data.getParityData())
        .filter(map -> hasParity)
        .map(map -> map.get(data.getParity()))
        .filter(r -> data.getParity() == parity)
        .filter(r -> r != null && BONUS == r.getType())
        .mapNotNull(NardsRewardParityData::getPrize)
        .defaultIfEmpty(0);
    return Mono.zip(t1, t2)
        .map(t -> t.getT1() + t.getT2())
        .map(prize -> new NardsWinCalculateResult()
            .setWinCombination(winComb)
            .setParity(parity)
            .setPrize(prize * Math.max(1, data.getMultiplier())));
  }

  private ParityType calculateParity(List<Integer> winCombination) {
    Map<Boolean, Long> counts = winCombination.stream()
        .collect(Collectors.partitioningBy(n -> n % 2 == 0, Collectors.counting()));
    long even = counts.getOrDefault(true, 0L);
    long odd = counts.getOrDefault(false, 0L);
    if (even > odd) return ParityType.EVEN;
    if (odd > even) return ParityType.ODD;
    return ParityType.FIFTY_FIFTY;
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.NARDS;
  }
}
