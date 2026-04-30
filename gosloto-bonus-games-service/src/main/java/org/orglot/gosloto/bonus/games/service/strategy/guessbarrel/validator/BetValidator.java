package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.validator;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyCouponDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class BetValidator {

  private static final double MULT_1_5 = 1.5;
  private static final double MULT_65 = 65.0;
  private static final double MULT_7 = 7.0;

  public void validateMultiplier(Double multiplier, List<BonusGameBuyCouponDto> coupons) {
    for (BonusGameBuyCouponDto coupon : coupons) {
      var parity = coupon.getParity();
      switch (parity) {
        case "DIRECT" -> {
          if (Double.compare(multiplier, MULT_65) != 0) {
            throw new IllegalArgumentException(
                "Multiplier for direct must be 65, actual multiplier: " + multiplier);
          }
        }
        case "DOZEN" -> {
          if (Double.compare(multiplier, MULT_7) != 0) {
            throw new IllegalArgumentException(
                "Multiplier for dozen must be 7, actual multiplier: " + multiplier);
          }
        }
        case "ODD", "EVEN" -> {
          if (Double.compare(multiplier, MULT_1_5) != 0) {
            throw new IllegalArgumentException(
                "Multiplier for odd and even must be 1.5, actual multiplier: " + multiplier);
          }
        }
        default -> throw new IllegalArgumentException("unknown bet type: " + parity);
      }
    }
  }

  public void validatePrice(Integer price, int minPrice, int maxPrice) {
    if (price == null || price < minPrice || price > maxPrice) {
      throw new IllegalArgumentException("price must be between %d and %d  for GuessBarrel".formatted(minPrice, maxPrice));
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
