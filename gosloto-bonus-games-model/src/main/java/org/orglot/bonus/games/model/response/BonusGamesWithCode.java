package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamesWithCode {
    /**
     * Список бонусных игр с соответствующими кодами (code)
     */
    private Map<String, Integer> bonusGamesWithCode;
}
