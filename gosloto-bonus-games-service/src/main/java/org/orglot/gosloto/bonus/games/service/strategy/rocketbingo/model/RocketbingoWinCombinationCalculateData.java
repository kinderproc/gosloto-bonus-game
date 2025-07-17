package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.util.CollectionUtils;

import java.util.List;
import javax.validation.constraints.AssertTrue;

@Data
@Accessors(chain = true)
public class RocketbingoWinCombinationCalculateData {
    private List<Integer> played;

    @AssertTrue
    public boolean isValid() {
        return !CollectionUtils.isEmpty(played);
    }
}
