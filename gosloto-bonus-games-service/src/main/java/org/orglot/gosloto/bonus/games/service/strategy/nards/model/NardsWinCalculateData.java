package org.orglot.gosloto.bonus.games.service.strategy.nards.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.util.CollectionUtils;

import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Positive;

@Data
@Accessors(chain = true)
public class NardsWinCalculateData {

  @Valid
  private NardsRewardCombinationData combinationData;

  @Valid
  private NardsRewardParityData parityData;

  private List<Integer> combination;
  private List<Integer> extraCombination;

  @Positive
  private int multiplier;

  @AssertTrue
  public boolean isValid() {
    return ObjectUtils.allNotNull(combinationData, combination) ||
        ObjectUtils.allNull(combinationData, combination) &&
        !CollectionUtils.isEmpty(extraCombination) ||
        ObjectUtils.isNotEmpty(parityData);
  }
}
