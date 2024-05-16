package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Сессия игры пользователя
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSession {
    private UUID uuid;
    /**
     * идентификатор пользователя
     */
    private Long userId;
    /**
     * тип игры
     */
    private String gameType;
    /**
     * статус
     */
    private SessionState sessionState;
    /**
     * номер билета
     */
    @Deprecated
    private Long ticketId;
    /**
     * идентификатор элемента пазла
     */
    @Deprecated
    private String puzzleItemId;
    /**
     * Выигрыш
     */
    private List<Integer> prize;

    @Deprecated
    private Long scalePositionId;
    /**
     * Ставка пользователя (json)
     */
    private String bet;

    /**
     * идентификатор инвойса
     */
    private Long invoiceId;
    /**
     * идентификатор транзакции в SAP
     */
    private String sapTransactionId;
    /**
     * Дополнительная награда
     */
    private String reward;
    /**
     * дата создания
     */
    private Date createDate;
    /**
     * дата обновления
     */
    private Date updateDate;
}
