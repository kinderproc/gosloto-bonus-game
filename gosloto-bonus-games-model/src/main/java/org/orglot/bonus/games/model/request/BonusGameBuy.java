package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuy {
    private Long userId;
    private String mobile;
    private String gameType;
    @Deprecated
    private Long nominalID;
    private Integer mode;
    private Integer price;
}
