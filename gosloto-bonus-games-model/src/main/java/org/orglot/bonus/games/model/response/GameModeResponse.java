package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Информация о режиме
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameModeResponse {
    /**
     * Номер режима
     */
    private Integer modeNumber;
    /**
     * Выбранная стоимость данного режима
     */
    private List<Integer> prices;
}
