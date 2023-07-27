package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Элемент пазла
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PuzzleItem {
    private Long id;
    /**
     * тип бонусной игры
     */
    private String gameType;
    /**
     * идентификатор позиции шкалы
     */
    private long scalePositionId;
    /**
     * координата элемента пазла
     */
    private String puzzleItemValue;
    /**
     * идентификатор пазла
     */
    private int puzzleId;
    /**
     * ссылка на картинку элемента пазла
     */
    private String url;
}
