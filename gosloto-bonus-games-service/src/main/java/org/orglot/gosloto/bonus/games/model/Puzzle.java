package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.BonusGameType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Puzzle {
    private Long id;
    private BonusGameType gameType;
    private String url;
    private Integer prize;

    public Puzzle(BonusGameType gameType, String url) {
        this.gameType = gameType;
        this.url = url;
    }
}
