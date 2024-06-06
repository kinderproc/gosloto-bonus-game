package org.orglot.gosloto.bonus.games.model.prize;

import lombok.Data;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.gosloto.bonus.games.service.PrizeService;

/**
 * Данные об интервале
 */
@Data

public class Range {

    private static final Integer DEFAULT_COUNT = 1;
    /**
     * Начало интервала
     */
    private Integer intervalBegin;
    /**
     * Конец интервала
     */
    private Integer intervalEnd;
    /**
     * Тип приза для заданного интервала
     */
    private PrizeType prizeType;
    /**
     * Количество для данного типа приза
     */
    private Integer count;
    /**
     * Значение для данного типа приза
     */
    private String value;

    public static Range emptyEndRange() {
        var emptyEndRange = new Range();
        emptyEndRange.setIntervalBegin(null);
        emptyEndRange.setIntervalEnd(PrizeService.INTERVAL_MAX);
        emptyEndRange.setPrizeType(PrizeType.EMPTY);
        emptyEndRange.setCount(DEFAULT_COUNT);
        emptyEndRange.setValue(null);
        return emptyEndRange;
    }
}
