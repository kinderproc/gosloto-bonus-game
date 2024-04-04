package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Date;
import java.util.List;

/**
 * Информация о пазле для конкретной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameCollection {
    /**
     * Дата создания
     */
    private Date createDate;
    /**
     * Идентификатор пазла
     */
    private Long puzzleID;
    /**
     * Урл на изображение пазла
     */
    private String puzzleURL;
    /**
     * Тип игры
     */
    private String gameType;
    /**
     * Список элементов пазла
     */
    private List<BonusGameCollectionItem> puzzleItems;
}
