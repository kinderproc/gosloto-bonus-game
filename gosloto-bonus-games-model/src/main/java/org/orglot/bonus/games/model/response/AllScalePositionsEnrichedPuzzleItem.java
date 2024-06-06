package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Модель со списком шкал в соответствии с типом игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllScalePositionsEnrichedPuzzleItem {
    /**
     * Список шкал в соответствии с типом игры
     */
    List<ScalePositionsEnrichedPuzzleItem> items;
}
