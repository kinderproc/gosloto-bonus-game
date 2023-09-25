package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuzzleItemWithSessionCreateDate {
    private String gameType;
    private long scalePositionId;
    private String puzzleItemId;
    private int puzzleId;
    private String url;
    private Date sessionCreateDate;
}
