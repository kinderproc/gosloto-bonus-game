package org.orglot.bonus.games.model.response.config;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.orglot.bonus.games.model.response.GameModeResponse;

import java.util.List;

/**
 * Модель конфигураций (для запуска) бонусной игры режимного типа (для актуальных игр)
 */
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
public class ModeTypeGameConfig extends AbstractGameConfig {

    /**
     * Уровни игры и их стоимости
     * ключ - номер сложности
     * значение - список стоимостей (ставок)
     */
    private List<GameModeResponse> modes;

    public ModeTypeGameConfig(List<GameModeResponse> modes, String gameType) {
        super(gameType);
        this.modes = modes;
    }

    public ModeTypeGameConfig() {
        super();
        this.modes = null;
    }
}
