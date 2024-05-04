package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;

import java.util.List;

/**
 * Информация о режиме игры
 */
@Data
public class Mode {
    /**
     * Номер режима
     */
    private Integer id;
    /**
     * Цена
     */
    private List<Integer> prices;
    /**
     * Идентификатор конфига для расчета приза
     */
    private List<Integer> randomPrizeIds;
    /**
     * Идентификаторы конфиг для расчета наград (сколько идентификаторов - столько расчетов)
     */
    private List<Integer> randomRewardIds;
}
