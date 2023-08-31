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

    public BonusGamePlayStatus(Status status) {
        this.status = status;
    }

    public BonusGamePlayStatus(Status status, String error) {
        this.status = status;
        this.error = error;
    }
}
