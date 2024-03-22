package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.config.AbstractGameConfig;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BonusGameStateOrUserSession {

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
     * список позиций шкалы игры с подобранным элементом пазла
     */
    private AbstractGameConfig gameConfig;

    public static BonusGameStateOrUserSession buildWithSessionUUID(UUID sessionUUID) {
        return BonusGameStateOrUserSession.builder()
                .sessionUUID(sessionUUID)
                .build();
    }

    public static BonusGameStateOrUserSession buildWithGameConfig(AbstractGameConfig gameConfig) {
        return BonusGameStateOrUserSession.builder()
                .gameConfig(gameConfig)
                //.scalePositionWithPuzzleItemList(scalePositions)
                .build();
    }
}
