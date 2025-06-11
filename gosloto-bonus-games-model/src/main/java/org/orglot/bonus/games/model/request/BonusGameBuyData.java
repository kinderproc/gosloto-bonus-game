package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Информация о бонусной игре
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuyData {

  private int multiplier;
  private List<BonusGameBuyCoupon> coupons;
}
