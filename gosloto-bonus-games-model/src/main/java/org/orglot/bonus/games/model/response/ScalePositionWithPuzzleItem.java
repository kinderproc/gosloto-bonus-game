package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Позиция шкалы с подобранным элементом пазла
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScalePositionWithPuzzleItem {
    /**
     * цена билета
     */
    private int price;
    /**
     * значение элемента пазла (порядковый номер элемента в пазле)
     */
    private Integer puzzleItemId;
    /**
     * ссылка на картинку элемента пазла
     */
    private String url;
    /**
     * идентификатор номинала
     */
    private Long nominalID;
}
