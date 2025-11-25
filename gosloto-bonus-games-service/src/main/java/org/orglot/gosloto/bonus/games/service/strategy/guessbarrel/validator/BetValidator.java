package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.validator;

import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyCouponDto;

import java.math.BigDecimal;
import java.util.List;

public class BetValidator {

  private static final BigDecimal MULT_1_5 = new BigDecimal("1.5");
  private static final BigDecimal MULT_65 = new BigDecimal("65");
  private static final BigDecimal MULT_7 = new BigDecimal("7");

  public void validateMultiplier(Double multiplier) {
    if (multiplier == null) {
      throw new IllegalArgumentException("Multiplier must not be null");
    }
    var value = BigDecimal.valueOf(multiplier);
    boolean allowed = value.compareTo(MULT_1_5) == 0 || value.compareTo(MULT_65) == 0 || value.compareTo(MULT_7) == 0;
    if (!allowed) {
      throw new IllegalArgumentException("Unsupported multiplier for GuessBarrel: " + multiplier);
    }
  }

  public void validatePrice(Integer price) {
    if (price == null || price < 10 || price > 100) {
      throw new IllegalArgumentException("price must be between 10 and 100 for GuessBarrel");
    }
  }

  public void validateTypeAndSelection(List<BonusGameBuyCouponDto> coupons, Integer maxRange) {
    for (BonusGameBuyCouponDto coupon: coupons) {
      var selection = coupon.getSelection();
      switch (coupon.getParity()) {
        case "DIRECT":
          if (selection == null || selection < 1 || selection > maxRange) {
            throw new IllegalArgumentException(
                String.format("For DIRECT the number must be from 1 to %d", maxRange));
          }
          break;
        case "DOZEN":
          if (selection == null || selection < 1 || selection > 10) {
            throw new IllegalArgumentException("For DOZEN the number must be from 1 to 10");
          }
          break;
        case "ODD", "EVEN":
          if (selection != null && (selection < 1 || selection > maxRange)) {
            throw new IllegalArgumentException("Selection must be from 1 to " + maxRange);
          }
          break;
        default:
          throw new IllegalArgumentException("unknown bet type: " + coupon.getParity());
      }
    }
  }
}
