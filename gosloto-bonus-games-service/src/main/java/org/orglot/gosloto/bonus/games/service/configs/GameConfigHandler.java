package org.orglot.gosloto.bonus.games.service.configs;

import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import reactor.core.publisher.Mono;

public interface GameConfigHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    Boolean supportedGame(Game game);

    Mono<? extends AbstractGameConfig> getGameConfig(Game game, Long userId);

}
