package org.orglot.gosloto.bonus.games.service.strategy.ruslotto.model;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class RuslottoWinCalculateResult {

  /**
   * выигрышная комбинация
   */
  private List<Integer> winCombination;
  /**
   * приз
   */
  private Integer prize;
}
