package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.enums.GuessBarrelType;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.model.GuessBarrelWinCalculateData;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.service.GuessBarrelCalcWinCombinationService;
import org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.validator.BetValidator;
import org.orglot.gosloto.bonus.games.service.strategy.model.BetCoupon;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyExecuteData;
import org.orglot.gosloto.bonus.games.service.strategy.model.DrawInfo;
import org.orglot.gosloto.bonus.games.service.strategy.model.StructuredData;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuples;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class GuessBarrelSoftGameBuyExecuteStrategy implements BonusGameBuyExecuteStrategy {

  private static final Integer MIN_RANDOM = 1;
  private static final Integer MAX_RANDOM = 90;

  private final UserSessionService userSessionService;
  private final BonusGameSettingsService bonusGameSettingsService;
  private final GuessBarrelCalcWinCombinationService winCombinationService;
  private final GuessBarrelWinCalculator winCalculator;
  private final LogRepository logRepository;
  private final BetValidator betValidator;
  private final Random random = new Random();

  @Override
  public Mono<UUID> execute(BonusGameBuyExecuteData data) {
    var gameBuy = data.getBonusGameBuy();
    betValidator.validateMultiplier(data.getMultiplier(), data.getCoupons());
    betValidator.validateTypeAndSelection(data.getCoupons(), MAX_RANDOM);
    betValidator.validatePrice(gameBuy.getModePrice());
    var priceStatistic = bonusGameSettingsService
        .getByGameType(data.getBonusGameBuy().getGameType())
        .getModes()
        .stream()
        .mapToInt(Mode::getPrice)
        .summaryStatistics();
    betValidator.validatePrice(gameBuy.getModePrice(), priceStatistic.getMin(), priceStatistic.getMax());
    int generatedNumber = random.nextInt(MAX_RANDOM) + MIN_RANDOM;
    return Flux.fromIterable(data.getCoupons())
        .flatMap(couponDto -> {
          var betType = couponDto.getParity();
          var selection = couponDto.getSelection();
          var isWin = winCalculator.isWin(betType, selection, generatedNumber);
          PrizeSubType prizeSubType;
          if (isWin) {
            var guessType = GuessBarrelType.fromBetNumber(gameBuy.getModePrice());
            prizeSubType = PrizeSubType.valueOf(guessType.name());
          } else {
            prizeSubType = PrizeSubType.WITHOUT_GUESSBARREL;
          }
          var calcData = new GuessBarrelWinCalculateData()
              .setPrizeSubType(prizeSubType)
              .setMultiplier(data.getMultiplier())
              .setPrice(data.getPrice())
              .setRewardRandomId(data.getRewardsIds().get(0))
              .setGeneratedNumber(generatedNumber)
              .setWin(isWin);
          return winCombinationService.calculate(calcData)
              .map(winResult -> Tuples.of(couponDto, winResult));
        })
        .collectList()
        .flatMap(list -> {
          var betCoupons = list.stream()
              .map(tuple -> {
                var coupon = tuple.getT1();
                var winResult = tuple.getT2();
                var drawInfo = new DrawInfo().setStructured(
                    new StructuredData().setPlayed(List.of(winResult.getGeneratedNumber()))
                );
                return new BetCoupon()
                    .setCombination(coupon.getCombination())
                    .setExtraCombination(Collections.emptyList())
                    .setParity(coupon.getParity())
                    .setSelection(coupon.getSelection())
                    .setPrize(winResult.getPrize())
                    .setDrawInfo(drawInfo);
              })
              .toList();
          String betData = BetDataService.toLotteryJsonBetData(
              gameBuy.getMode(),
              data.getPrice(),
              gameBuy.getModePrice(),
              bonusGameSettingsService.getPriceIndex(
                  BonusGameType.valueOf(gameBuy.getGameType()),
                  data.getPrice()
              ),
              data.getMultiplier(),
              betCoupons
          );
          List<Integer> prizeList = betCoupons.stream()
              .map(BetCoupon::getPrize)
              .map(p -> Objects.requireNonNullElse(p, 0))
              .toList();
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
                      prizeList.stream().mapToInt(Integer::intValue).sum(),
                      NewBonusGameSessionMessage.SessionState.CREATE
                  )
              ));
        });
  }

  @Override
  public BonusGameType getGameType() {
    return BonusGameType.RUSLOTTODRAWING_SOFT;
  }
}
