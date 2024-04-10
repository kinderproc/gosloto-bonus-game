package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameCompleteResult {
    private Integer prize;

    public static GameCompleteResult empty() {
        return GameCompleteResult.builder().build();
    }
}
