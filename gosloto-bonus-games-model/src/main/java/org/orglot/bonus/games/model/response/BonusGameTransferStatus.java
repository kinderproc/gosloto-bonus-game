package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameTransferStatus {
    private Status status;
    private String error;

    public BonusGameTransferStatus(Status status) {
        this.status = status;
    }
}
