package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Puzzle {
    private Long id;
    private Game gameType;
    private String url;

    public Puzzle(Game gameType, String url) {
        this.gameType = gameType;
        this.url = url;
    }
}
