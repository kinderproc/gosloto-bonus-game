package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Позиция шкалы
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScalePosition {
    private long id;
    /**
     * тип игры
     */
    private String gameType;
    /**
     * цена билета
     */
    private int price;
    /**
     * Величина приза в данной категории
     */
    private int prize;
    /**
     * Выигрышные позиции
     */
    private Map<String, String> scale;
    /**
     * Позиция на шкале
     */
    private int mark;
}
