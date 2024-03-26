package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamePlayStatus {
    private PurchaseStatus status;
    private String error;
    private Integer prize;
    private UUID sessionUUID;
    private Map<String, String> scale;

    public BonusGamePlayStatus(PurchaseStatus status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGamePlayStatus(PurchaseStatus status, UUID sessionUUID) {
        this.status = status;
        this.sessionUUID = sessionUUID;
    }

    public BonusGamePlayStatus(PurchaseStatus status, UUID sessionUUID, Map<String, String> scale) {
        this.status = status;
        this.sessionUUID = sessionUUID;
        this.scale = scale;
    }

    public BonusGamePlayStatus(PurchaseStatus status, Integer prize, UUID sessionUUID) {
        this.status = status;
        this.prize = prize;
        this.sessionUUID = sessionUUID;
    }
}
