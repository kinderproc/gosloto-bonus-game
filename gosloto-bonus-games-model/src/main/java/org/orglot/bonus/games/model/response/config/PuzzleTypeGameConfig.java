package org.orglot.bonus.games.model.response.config;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;

import java.util.List;

/**
 * Модель конфигураций (для запуска) бонусной игры пазлового типа (для неактуальных игр)
 */
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
public class PuzzleTypeGameConfig extends AbstractGameConfig {
    /**
     * Список позиций шкалы игры с подобранным элементом пазла
     */
    private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;

    public PuzzleTypeGameConfig(List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemListString, String gameType) {
        super(gameType);
        this.scalePositionWithPuzzleItemList = scalePositionWithPuzzleItemListString;
    }

    public PuzzleTypeGameConfig() {
        super();
        this.scalePositionWithPuzzleItemList = null;
    }
}
