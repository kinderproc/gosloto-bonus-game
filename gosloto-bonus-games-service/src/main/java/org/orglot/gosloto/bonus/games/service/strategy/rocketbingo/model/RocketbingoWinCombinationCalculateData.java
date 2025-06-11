package org.orglot.gosloto.bonus.games.service.strategy.rocketbingo.model;

import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.util.CollectionUtils;

import javax.validation.constraints.AssertTrue;
import java.util.List;

@Data
@Accessors(chain = true)
public class RocketbingoWinCombinationCalculateData {
    private List<Integer> played;

    @AssertTrue
    public boolean isValid() {
        return CollectionUtils.isEmpty(played);
    }
}
