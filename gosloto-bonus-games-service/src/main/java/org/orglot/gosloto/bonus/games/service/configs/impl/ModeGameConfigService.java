package org.orglot.gosloto.bonus.games.service.configs.impl;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.service.configs.GameConfigHandler;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ModeGameConfigService implements GameConfigHandler {

    private final GameConfigProperties gameConfigProperties;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.SAPPER, Game.KUZMICH, Game.SWEETS_CARNIVAL, Game.LUCKY_CHARGE).contains(game);
    }

    /**
     * Получение конфигов по типу игры из свойств сервиса (games-config)
     * @param game - тип игры
     * @param userId - не используется
     * @return ModeTypeGameConfig
     */
    @Override
    public AbstractGameConfig getGameConfig(Game game, Long userId) {
        var modes = gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes();
        List<GameModeResponse> gameModeResponseList = new ArrayList<>();
        modes.forEach((k, v) -> gameModeResponseList.add(GameModeResponse.builder().modeNumber(k).prices(v).build()));
        return new ModeTypeGameConfig(gameModeResponseList, game.name());
    }
}
