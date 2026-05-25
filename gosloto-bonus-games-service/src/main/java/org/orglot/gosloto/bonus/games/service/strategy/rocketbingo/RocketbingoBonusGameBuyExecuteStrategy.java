package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.bonus.games.service.strategy.model.BetCoupon;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyCouponDto;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyExecuteData;
import org.orglot.gosloto.bonus.games.service.strategy.model.DrawInfo;
import org.orglot.gosloto.bonus.games.service.strategy.model.StructuredData;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model.RocketbingoWinCombinationCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.service.RocketbingoCalcWinCombinationService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RocketbingoBonusGameBuyExecuteStrategy implements BonusGameBuyExecuteStrategy {

  private static final int MAX_REWARDS_COUNT = 2;

  private final RewardService rewardService;
  private final UserSessionService userSessionService;
  private final BonusGameSettingsService bonusGameSettingsService;
  private final RocketbingoCalcWinCombinationService rocketbingoCalcWinCombinationService;
  private final LogRepository logRepository;

  @Override
  public Mono<UUID> execute(BonusGameBuyExecuteData data) {
    var rewardsIds = data.getRewardsIds();
    return Flux.fromIterable(data.getCoupons())
        .flatMap(couponDto -> rewardService.getRandomRewardsByRandomIds(rewardsIds)
            .take(1)
            .single()
            .flatMap(firstReward -> Mono.justOrEmpty(firstReward)
                .filterWhen(reward -> Mono.justOrEmpty(reward.getPrizeSubType())
                    .map(PrizeSubType::parseOrNull)
                    .map(prizeSubType -> PrizeType.WIN_CATEGORIES_ROCKETBINGO == prizeSubType.getType())
                    .defaultIfEmpty(false)
                )
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Not valid prizeSubType for ROCKETBINGO")))
                .map(Reward::getId)
                .switchIfEmpty(Mono.error(new NoSuchElementException("Reward value must not be null for ROCKETBINGO")))
                .flatMap(realId -> rewardService.getRandomRewardByRandomId(realId)
                      .map(realReward -> Tuples.of(firstReward, realReward))
                )
            )
            .single()
            .map(tuple -> {
              var firstReward = tuple.getT1();
              var realReward = tuple.getT2();
              var calcData = new RocketbingoWinCombinationCalculateData()
                  .setMultiplier(data.getMultiplier())
                  .setReward(realReward)
                  .setPrizeSubType(PrizeSubType.parseOrNull(firstReward.getPrizeSubType()))
                  .setPlayed(couponDto.getCombination());
              return Tuples.of(couponDto, calcData);
            })
        )
        .collectList()
        .flatMap(couponList -> {
          var coupons = couponList.stream()
              .map(Tuple2::getT1)
              .toList();
          List<RocketbingoWinCombinationCalculateData> calculateData = couponList.stream()
              .map(Tuple2::getT2)
              .toList();
          return rocketbingoCalcWinCombinationService
              .calculateCombined(calculateData)
              .map(winResults -> Tuples.of(coupons, winResults));
        })
        .flatMap(couponsAndWinResults -> {
          List<BonusGameBuyCouponDto> coupons = couponsAndWinResults.getT1();
          var winResults = couponsAndWinResults.getT2();
          List<Integer> winCombination = winResults.get(0).getWinCombination();
          List<BetCoupon> betCoupons = new ArrayList<>();
          for (int i = 0; i < coupons.size(); i++) {
            var coupon = coupons.get(i);
            var winResult = winResults.get(i);
            var drawInfo = new DrawInfo().setStructured(
                new StructuredData().setPlayed(winCombination)
            );
            betCoupons.add(new BetCoupon()
                .setCombination(coupon.getCombination())
                .setExtraCombination(Collections.emptyList())
                .setParity(null)
                .setPrize(winResult.getPrize())
                .setDrawInfo(drawInfo));
          }
          int totalPrize = betCoupons.stream()
              .map(BetCoupon::getPrize)
              .filter(Objects::nonNull)
              .mapToInt(Integer::intValue)
              .sum();
          var gameBuy = data.getBonusGameBuy();
          String betData = BetDataService.toLotteryJsonBetData(
              gameBuy.getMode(),
              data.getPrice(),
              gameBuy.getModePrice(),
              bonusGameSettingsService.getPriceIndex(
                  BonusGameType.valueOf(gameBuy.getGameType()),
                  data.getPrice()
              ),
              data.getMultiplier(),
              data.getGameUrl(),
              betCoupons
          );
          List<Integer> prizeList = List.of(totalPrize);
          return userSessionService
              .createUserSession(
                  data.getNewUUID(),
                  gameBuy.getGameType(),
                  data.getPaymentKind(),
                  data.getPaymentId(),
                  gameBuy.getUserId(),
                  betData,
                  data.getSapTransactionId(),
                  prizeList,
                  data.getPlatform(),
                  data.getOs()
              )
              .doOnNext(uuid -> logRepository.log(
                  new NewBonusGameSessionMessage(
                      gameBuy.getGameType(),
                      data.getPrice(),
                      totalPrize,
                      NewBonusGameSessionMessage.SessionState.CREATE
                  )
              ));
        });
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.BINGOLUKOMORIE;
  }
}
