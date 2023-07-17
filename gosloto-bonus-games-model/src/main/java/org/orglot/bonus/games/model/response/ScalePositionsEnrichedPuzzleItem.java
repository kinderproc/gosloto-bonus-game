package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Список позиций шкалы с подобранным элементом пазла для конкретной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScalePositionsEnrichedPuzzleItem {
    /**
     * тип игры
     */
    private String gameType;
    /**
     * список позиций шкалы игры с подобранным элементом пазла
     */
    private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;
}
