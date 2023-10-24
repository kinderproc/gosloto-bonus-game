package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuzzleItemWithSessionCreateDate {
    private long scalePositionId;
    private String puzzleItemId;
    private Long puzzleId;
    private String url;
    private Date sessionCreateDate;
    private Long userId;
    private SessionState sessionState;
}
