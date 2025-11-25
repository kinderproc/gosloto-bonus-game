package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel.model;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GuessBarrelWinCalculateResult {

  private Integer prize;
  private Integer generatedNumber;
}
