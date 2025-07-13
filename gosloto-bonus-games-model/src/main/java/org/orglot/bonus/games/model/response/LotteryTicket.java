package org.orglot.bonus.games.model.response;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class LotteryTicket {

  private List<Reward> rewards;
  private Integer totalPrize;
  private LotteryTicketData data;
  private LotteryDrawInfo drawInfo;
}
