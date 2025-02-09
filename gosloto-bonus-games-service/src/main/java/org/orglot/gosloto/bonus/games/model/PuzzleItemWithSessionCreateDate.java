package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PuzzleItemWithSessionCreateDate {
    private Long id;
    private String url;
    private Integer position;
    private Long puzzleId;
    private String puzzleUrl;
    private String puzzleGameType;
    private String puzzleName;
    private String puzzleType;
    private String puzzleRarity;
    private Integer puzzlePrize;
    private Integer userPuzzleCollectedCount;
    private Boolean userPuzzleCollected;
    private Instant sessionCreateDate;
}
