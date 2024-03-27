package org.orglot.bonus.games.model.response.config;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public abstract class AbstractGameConfig {
    protected String gameType;

    public AbstractGameConfig() {
        this.gameType = null;
    }
}
