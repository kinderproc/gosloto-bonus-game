package org.orglot.bonus.games.model.response.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

/**
 * Общая модель конфигураций (для запуска) бонусной игры
 */
@Data
@Getter
@Setter
@AllArgsConstructor
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ModeTypeGameConfig.class, name = "modeTypeGameConfig"),
        @JsonSubTypes.Type(value = PuzzleTypeGameConfig.class, name = "puzzleTypeGameConfig")
})
public abstract class AbstractGameConfig {
    protected String gameType;

    public AbstractGameConfig() {
        this.gameType = null;
    }
}
