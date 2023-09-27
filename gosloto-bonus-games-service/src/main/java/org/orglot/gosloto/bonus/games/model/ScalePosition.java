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
     * Выигрышные позиции
     */
    private Map<String, String> scale;

    public ScalePosition(String gameType, int price, Map<String, String> scale) {
        this.gameType = gameType;
        this.price = price;
        this.scale = scale;
    }
}
