package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.response.Reward;
import org.springframework.util.CollectionUtils;

import java.util.List;
import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Positive;

@Data
@Accessors(chain = true)
public class RocketbingoWinCombinationCalculateData {
    private List<Integer> played;

    @Positive
    private int multiplier;

    private Reward reward;

    private PrizeSubType prizeSubType;

    @AssertTrue
    public boolean isValid() {
        return !CollectionUtils.isEmpty(played);
    }
}
