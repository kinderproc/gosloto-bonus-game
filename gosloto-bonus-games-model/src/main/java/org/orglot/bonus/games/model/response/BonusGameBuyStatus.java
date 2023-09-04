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
    private Long sessionId;

    public BonusGameBuyStatus(Status status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGameBuyStatus(Status status, Long sessionId) {
        this.status = status;
        this.sessionId = sessionId;
    }
}
