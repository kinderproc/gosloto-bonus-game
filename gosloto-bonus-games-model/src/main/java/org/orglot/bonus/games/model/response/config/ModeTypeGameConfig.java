package org.orglot.bonus.games.model.response.config;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Getter
public class ModeTypeGameConfig extends AbstractGameConfig {

    /**
     * Уровни игры и их стоимости
     * ключ - номер сложности
     * значение - список стоимостей (ставок)
     */
    private Map<Integer, List<Integer>> modes;

    public ModeTypeGameConfig(Map<Integer, List<Integer>> modes, String gameType) {
        super(gameType);
        this.modes = modes;
    }
}
