package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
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
     * Стоимостной сегмент игры (1 -минимальная стоимость, 2- стоимость второго уровня и т.д.)
     */
    private Integer priceSegment;
    /**
     * Список стоимостей данного режима и соответствующие им шкалы
     */
    private List<PriceAndScaleOfMode> priceAndScale = new ArrayList<>();
    /**
     * Фрагмент пазла
     */
    private Reward puzzleReward;
    /**
     * Русскоязычное описание режима
     */
    private String description;
    /**
     * Возможные награды для данного режима
     */
    private List<Reward> rewards = new ArrayList<>();

    public void setRewards(List<Reward> rewards) {
        this.rewards = (rewards != null) ? rewards : new ArrayList<>();
    }
}
