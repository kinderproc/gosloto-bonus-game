package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;
import org.orglot.gosloto.bonus.games.model.prize.PrizeCalculationConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Конфигурации для расчета приза (планируется вынести в админку)
 */
@ConfigurationProperties(prefix = "prize-calculation")
@Data
public class PrizeCalculationProperties {
    private List<PrizeCalculationConfig> configs = new ArrayList<>();
}
