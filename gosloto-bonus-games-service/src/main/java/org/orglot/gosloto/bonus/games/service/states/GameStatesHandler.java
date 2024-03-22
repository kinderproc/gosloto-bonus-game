package org.orglot.gosloto.bonus.games.service.states;

import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;

public interface GameStatesHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    boolean supportedGame(Game game);

    AbstractGameConfig getGameConfig(Game game, Long userId);

}
