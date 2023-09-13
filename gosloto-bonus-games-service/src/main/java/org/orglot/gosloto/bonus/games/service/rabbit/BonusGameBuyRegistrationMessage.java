package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuyRegistrationMessage {
    public static final String TYPE_NAME = "rabbit.bonus.game.buy.registration";
    private String requestId;
    private Long userId;
    private String mobile;
    private UUID sessionUUID;
}
