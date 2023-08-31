package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuy {
    private Long userId;
    private String mobile;
    private String gameType;
    private Long puzzleItemId;
    private Integer price;
    private String origin;
}
