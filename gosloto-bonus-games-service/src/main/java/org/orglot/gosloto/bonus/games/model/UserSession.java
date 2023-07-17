package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSession {
    private Long id;
    private Long userId;
    private String gameType;
    private String sessionState;
    private long ticketId;
    private long puzzleItemId;
    private int prize;
    private Date createDate;
    private Date updateDate;
}
