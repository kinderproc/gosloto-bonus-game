package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuyStatus {
    private Status status;
    private String error;

    public BonusGameBuyStatus(Status status) {
        this.status = status;
    }


}
