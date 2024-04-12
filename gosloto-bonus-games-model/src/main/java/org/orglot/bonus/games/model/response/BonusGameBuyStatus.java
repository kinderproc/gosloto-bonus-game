package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuyStatus {
    private Status status;
    private String error;
    private UUID sessionUUID;

    public BonusGameBuyStatus(Status status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGameBuyStatus(Status status, UUID sessionUUID) {
        this.status = status;
        this.sessionUUID = sessionUUID;
    }
}
