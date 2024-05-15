package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Конфигурации для бонусных игр (планируется вынести в админку)
 */
@ConfigurationProperties(prefix = "games-config")
@Data
public class GameConfigProperties {

    /**
     * Цены пазлов (номиналы) для игр с пазлами
     */
    private Map<String, Integer> nominal = new LinkedHashMap<>();
    /**
     * Индивидуальные конфигурации для бонусных игр
     * ключ - название игры, значение - IndividualGameConfig
     */
    private Map<String, IndividualGameConfig> individual = Map.of();

    /**
     * Индивидуальная конфигурация для конкретной бонусной игры
     */
    @Data
    public static class IndividualGameConfig {
        /**
         * Код игры
         */
        private Integer gameCode;
        /**
         * Уровни игры и их стоимости
         * ключ - номер сложности
         * значение - список стоимостей (ставок)
         */
        private List<Mode> modes = new ArrayList<>();
    }

}
