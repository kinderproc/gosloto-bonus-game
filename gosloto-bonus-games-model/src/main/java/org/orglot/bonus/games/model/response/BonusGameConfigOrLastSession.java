package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.PuzzleTypeGameConfig;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Модель с конфигурацией для запуска игры, либо сессия уже запущенной игры
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BonusGameConfigOrLastSession {

    /**
     * SessionUUID
     */
    @Deprecated
    private UUID sessionUUID;

    /**
     * Данные о последней запущенной сессии бонусной игры
     */
    private LastSession lastSession;

    /**
     * Список позиций шкалы игры с подобранным элементом пазла
     */
    @Deprecated
    private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;

    /**
     * Возможные конфигурации игры для выбора пользователем
     */
    private AbstractGameConfig gameConfig;

    public static BonusGameConfigOrLastSession empty() {
       return BonusGameConfigOrLastSession.builder().build();
    }

    public static BonusGameConfigOrLastSession buildWithSessionUUID(UUID sessionUUID, Integer mode, Integer price,
                                                                    Map<String, String> scale, Integer prize) {
        return BonusGameConfigOrLastSession.builder()
                .lastSession(LastSession.builder()
                        .sessionUUID(sessionUUID)
                        .modeNumber(mode)
                        .price(price)
                        .prize(prize)
                        .scale(scale)
                        .build())
                .sessionUUID(sessionUUID)
                .build();
    }

    public static BonusGameConfigOrLastSession buildWithGameConfig(AbstractGameConfig gameConfig) {
        return BonusGameConfigOrLastSession.builder()
                .gameConfig(gameConfig)
                .scalePositionWithPuzzleItemList(gameConfig instanceof PuzzleTypeGameConfig ?
                        ((PuzzleTypeGameConfig) gameConfig).getScalePositionWithPuzzleItemList() : null)
                .build();
    }

}
