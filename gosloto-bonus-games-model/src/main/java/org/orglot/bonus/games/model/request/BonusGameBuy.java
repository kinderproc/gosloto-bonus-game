package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Информация для покупки бонусной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameBuy {
    /**
     * Идентификатор пользователя
     */
    private Long userId;
    /**
     * Номер телефона пользователя
     */
    private String mobile;
    /**
     * Тип игры
     */
    private String gameType;
    /**
     * Режим игры
     */
    private Integer mode;
    /**
     * Стоимость игры
     */
    private Integer price;
    /**
     * Источник
     */
    private String devicePlatform;

    /**
     * Данные игры
     */
    private BonusGameBuyData gameData;
}
