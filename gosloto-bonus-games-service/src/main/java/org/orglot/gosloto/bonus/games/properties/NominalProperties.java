package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Конфиг с ценами пазлов
 */
@ConfigurationProperties(prefix = "bonus")
@Data
public class NominalProperties {

    private Map<String, Integer> nominal = new LinkedHashMap<>();
}
