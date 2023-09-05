package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamePlayStatus {
    private Status status;
    private String error;
    private Integer prize;
    private Long sessionId;

    public BonusGamePlayStatus(Status status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGamePlayStatus(Status status, Long sessionId) {
        this.status = status;
        this.sessionId = sessionId;
    }

    public BonusGamePlayStatus(Status status, Integer prize, Long sessionId) {
        this.status = status;
        this.prize = prize;
        this.sessionId = sessionId;
    }
}
