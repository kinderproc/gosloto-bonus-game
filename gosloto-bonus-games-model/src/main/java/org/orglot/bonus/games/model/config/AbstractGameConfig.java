package org.orglot.bonus.games.model.config;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public abstract class AbstractGameConfig {
    protected final String gameType;
}
