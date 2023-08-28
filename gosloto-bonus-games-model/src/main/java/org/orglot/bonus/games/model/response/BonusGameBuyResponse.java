package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuyResponse {
    private String status;
    private String error;

    public BonusGameBuyResponse(String status) {
        this.status = status;
    }
}
