package org.orglot.bonus.games.model.response;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class LotteryTicketData {
  private Integer multiplier;
  private List<LotteryTicketDataCombination> combinations;
}
