package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.orglot.bonus.games.model.PrizeSubType;

@Data
@Accessors(chain = true)
public class GuessBarrelWinCalculateData {

  private PrizeSubType prizeSubType;
  private Long rewardRandomId;
  private Double multiplier;
  private Integer price;
  private Integer generatedNumber;
  private boolean win;
}
