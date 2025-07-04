package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameBuyCoupon;
import org.orglot.bonus.games.model.request.BonusGameBuyData;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.validate.group.LotteryValid;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.DefaultBuyService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.bonus.games.validation.GoslotoValidator;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class LotteryGameProcessService implements BonusGameProcessHandler {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final DefaultBuyService defaultBuyService;
  private final GoslotoValidator goslotoValidator;

  @Override
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.LOTTERY.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    goslotoValidator.validateAndExceptionIfFalse(gameBuy, "gameBuy", LotteryValid.class);
    enrichPrice(gameBuy);
    return defaultBuyService.buyGame(gameBuy, true);
  }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    //TODO будет реализовано в https://jira.tccenter.ru/browse/STLT-26667
    return Mono.empty();
  }

  @Override
  public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, int score, int avscore,
                                                    String mobile) {
    //TODO будет реализовано в https://jira.tccenter.ru/browse/STLT-26668
    return Mono.empty();
  }

  private void enrichPrice(BonusGameBuy gameBuy) {
    BonusGameBuyData gameData = gameBuy.getGameData();
    int multiplier = gameData.getMultiplier();
    List<BonusGameBuyCoupon> coupons = gameData.getCoupons();
    Integer baseCouponPrice = gameBuy.getPrice();
    gameBuy.setPrice(
        coupons
            .stream()
            .mapToInt(coupon -> calculatePrice(coupon, baseCouponPrice))
            .sum() * multiplier
    );
  }

  private int calculatePrice(BonusGameBuyCoupon coupon, int baseCouponPrice) {
    if (!CollectionUtils.isEmpty(coupon.getCombination()) && Objects.nonNull(coupon.getParity())) {
      return 2 * baseCouponPrice;
    }
    return baseCouponPrice;
  }
}
