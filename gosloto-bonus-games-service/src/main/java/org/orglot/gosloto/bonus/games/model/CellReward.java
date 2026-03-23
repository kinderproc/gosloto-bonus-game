package org.orglot.gosloto.bonus.games.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CellReward {

  private Integer number;

  @JsonProperty("reward_rule_id")
  private Long rewardRuleId;

  @JsonProperty("reward_source")
  private String rewardSource;

  @JsonProperty("is_collected")
  private Boolean isCollected;
}
