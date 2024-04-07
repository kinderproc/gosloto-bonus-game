package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * Информация об элементе пазла
 */
@Data
@Builder
@AllArgsConstructor
public class PuzzleItemInfo {
    /**
     * значение элемента пазла (составное поле X_Y, где X - идентификатор самого пазла, а Y - порядковый номер элемента в пазле)
     */
    private String puzzleItemId;
    /**
     * ссылка на картинку элемента пазла
     */
    private String url;
}
