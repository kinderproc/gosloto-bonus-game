package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponCellRewards {

  private String barCode;

  private List<CellReward> cells;
}
