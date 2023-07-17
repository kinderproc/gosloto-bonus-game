package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PuzzleItem {
    private Long id;
    private String gameType;
    private long scalePositionId;
    private String puzzleItemValue;
    private int puzzleId;
    private String url;
}
