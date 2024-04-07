package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * Дополнительная награда
 */
@Data
@Builder
@AllArgsConstructor
public class Reward {
    /**
     * Информация об элементе пазла
     */
    private PuzzleItemInfo puzzleItem;
}
