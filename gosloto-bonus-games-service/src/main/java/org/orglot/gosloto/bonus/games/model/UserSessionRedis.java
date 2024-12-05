package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSessionRedis {
    private UUID uuid;
    private Long userId;
    private String gameType;
    private SessionState sessionState;
    private Long ticketId;
    private Integer puzzleItemId;
    private Long scalePositionId;
    private String mobile;
    private String registrationRequestId;
    private Long invoiceId;
    private Integer price;

    public enum InvoiceStatus {
        NEW,
        REGISTERED,
        PENDING,
        COMPLETE,
        ERROR
    }
}
