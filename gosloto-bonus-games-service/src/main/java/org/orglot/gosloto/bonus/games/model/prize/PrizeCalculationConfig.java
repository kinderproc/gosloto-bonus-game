package org.orglot.gosloto.bonus.games.model.prize;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Конфиг списка интервалов для рассчета приза (от 1 до 10000)
 */
@Data
public class PrizeCalculationConfig {
    /**
     * Идентификатор списка интервалов
     */
    private Integer id;
    /**
     * Верхний диапазон вероятности
     */
    private Integer rangeLimit;
    /**
     * Список интервалов
     */
    private List<Range> ranges = new ArrayList<>();
}
