package org.orglot.bonus.games.model.response;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class LotteryDrawInfo {
  private String parity;
  private List<Integer> played;
}
