package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;

import java.util.ArrayList;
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
    private Integer price;
    /**
     * Шкала
     */
    private String scale;
    /**
     * Идентификатор конфига для расчета приза
     */
    private List<Integer> randomPrizeIds = new ArrayList<>();
    /**
     * Идентификаторы конфиг для расчета наград (сколько идентификаторов - столько расчетов)
     */
    private List<Integer> randomRewardIds = new ArrayList<>();
    /**
     * Русскоязычное описание режима
     */
    private String description;
    /**
     * Видимость режима
     */
    private boolean visible = true;
}
