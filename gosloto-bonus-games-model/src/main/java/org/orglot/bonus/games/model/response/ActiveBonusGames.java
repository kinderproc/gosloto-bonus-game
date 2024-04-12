package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * Модель со списком активных бонусных игр
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveBonusGames {
    /**
     * Список бонусных игр с параметрами
     */
    private List<GameTypeResponse> games;

    public static ActiveBonusGames empty() {
        return ActiveBonusGames.builder().games(Collections.emptyList()).build();
    }
}
