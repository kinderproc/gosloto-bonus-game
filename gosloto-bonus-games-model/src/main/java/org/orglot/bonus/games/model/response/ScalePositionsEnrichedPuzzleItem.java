package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Рекомендуемые пазлы для каждой позиции шкалы
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScalePositionsEnrichedPuzzleItem {
    private String gameType;
    private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;
}
