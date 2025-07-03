package org.orglot.gosloto.bonus.games.service.strategy.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import javax.validation.constraints.AssertTrue;

@Data
@Accessors(chain = true)
public class BetCoupon {

  private List<Integer> combination;
  private List<Integer> extraCombination;
  private String parity;
  private DrawInfo drawInfo;

  @AssertTrue
  public boolean isValid() {
    return !CollectionUtils.isEmpty(combination) ||
        !CollectionUtils.isEmpty(extraCombination) ||
        Objects.nonNull(parity);
  }
}
