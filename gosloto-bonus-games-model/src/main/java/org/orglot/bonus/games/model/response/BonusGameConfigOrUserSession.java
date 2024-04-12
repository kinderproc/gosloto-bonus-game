package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.PuzzleTypeGameConfig;

import java.util.List;
import java.util.UUID;

/**
 * Модель с конфигурацией для запуска игры, либо сессия уже запущенной игры
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BonusGameConfigOrUserSession {

    /**
     * SessionUUID
     */
    private UUID sessionUUID;

    /**
     * Список позиций шкалы игры с подобранным элементом пазла
     */
    @Deprecated
    private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;

    /**
     * Возможные конфигурации игры для выбора пользователем
     */
    private AbstractGameConfig gameConfig;

    public static BonusGameConfigOrUserSession empty() {
       return BonusGameConfigOrUserSession.builder().build();
    }

    public static BonusGameConfigOrUserSession buildWithSessionUUID(UUID sessionUUID) {
        return BonusGameConfigOrUserSession.builder()
                .sessionUUID(sessionUUID)
                .build();
    }

    public static BonusGameConfigOrUserSession buildWithGameConfig(AbstractGameConfig gameConfig) {
        return BonusGameConfigOrUserSession.builder()
                .gameConfig(gameConfig)
                .scalePositionWithPuzzleItemList(gameConfig instanceof PuzzleTypeGameConfig ?
                        ((PuzzleTypeGameConfig) gameConfig).getScalePositionWithPuzzleItemList() : null)

                .build();
    }

}
