package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Модель с результатом завершения бонусной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameCompleteResult {
    /**
     * Сумма выигрыша
     */
    private Integer prize;
}
