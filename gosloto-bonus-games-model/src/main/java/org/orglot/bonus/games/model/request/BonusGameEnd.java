package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameEnd {
    private Long userId;
    private String mobile;
    private String origin;
    private UUID sessionUUID;
}
