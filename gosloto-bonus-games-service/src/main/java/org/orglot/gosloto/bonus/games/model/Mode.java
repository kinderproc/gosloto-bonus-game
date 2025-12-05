package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Информация о режиме игры
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Mode {
    /**
     * Номер режима
     */
    private Integer number;
    /**
     * Стоимостной сегмент игры (1 -минимальная стоимость, 2- стоимость второго уровня и т.д.)
     */
    private Integer priceSegment;
    /**
     * Цена
     */
    private Integer price;
    /**
     * Размерность выигрышей призовой шкалы
     */
    private List<ScaleItem> scale;
    /**
     * Идентификатор конфига для расчета приза
     */
    private List<Long> randomPrizeIds;
    /**
     * Идентификаторы конфиг для расчета наград (сколько идентификаторов - столько расчетов)
     */
    private List<Long> randomRewardIds;
    /**
     * Идентификатор конфига для расчета награды в виде пазла
     */
    private Long puzzleRewardRandomId;
    /**
     * Русскоязычное описание режима
     */
    private String description;
    /**
     * Параметр отображения цены игры
     */
    private boolean visible;
}
