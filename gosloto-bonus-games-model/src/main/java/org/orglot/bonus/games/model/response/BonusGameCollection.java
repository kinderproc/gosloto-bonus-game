package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
public class BonusGameCollection {
    private Date createDate;
    private String puzzleID;
    private String puzzleURL;
    private List<BonusGameCollectionItem> puzzleItem;
}
