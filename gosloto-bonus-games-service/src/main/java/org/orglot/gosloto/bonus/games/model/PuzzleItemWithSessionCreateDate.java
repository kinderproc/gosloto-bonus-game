package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuzzleItemWithSessionCreateDate {
    private Integer puzzleItemId;
    private Long puzzleId;
    private String url;
    private Date sessionCreateDate;
}
