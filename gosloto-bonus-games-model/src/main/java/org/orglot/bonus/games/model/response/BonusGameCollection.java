package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameCollection {
    private Date createDate;
    private Long puzzleID;
    private String puzzleURL;
    private String gameType;
    private List<BonusGameCollectionItem> puzzleItems;
}
