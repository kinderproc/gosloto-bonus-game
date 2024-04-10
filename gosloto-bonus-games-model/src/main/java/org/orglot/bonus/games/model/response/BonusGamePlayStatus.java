package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamePlayStatus {
    private PlayStatusResponse status;
    private String error;
    private Integer prize;
    private UUID sessionUUID;
    private Map<String, String> scale;

    public BonusGamePlayStatus(PlayStatusResponse status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, UUID sessionUUID) {
        this.status = status;
        this.sessionUUID = sessionUUID;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, UUID sessionUUID, Map<String, String> scale) {
        this.status = status;
        this.sessionUUID = sessionUUID;
        this.scale = scale;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, Integer prize, UUID sessionUUID) {
        this.status = status;
        this.prize = prize;
        this.sessionUUID = sessionUUID;
    }

    public static BonusGamePlayStatus empty() {
        return BonusGamePlayStatus.builder().build();
    }

}
