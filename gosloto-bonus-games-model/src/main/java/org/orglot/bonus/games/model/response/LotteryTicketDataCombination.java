package org.orglot.bonus.games.model.response;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class LotteryTicketDataCombination {
  private List<Integer> numbers;
  private List<Integer> extraNumbers;
  private String parity;
}
