package org.orglot.gosloto.bonus.games.service.configs.impl;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.configs.GameConfigHandler;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ModeGameConfigService implements GameConfigHandler {

    private final GameConfigProperties gameConfigProperties;
    private final ScalePositionService scalePositionService;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.MINESWEEPER, Game.SUPERKUZMICH).contains(game);
    }

    /**
     * Получение конфигов по типу игры из свойств сервиса (games-config)
     * @param game - тип игры
     * @param userId - не используется
     * @return ModeTypeGameConfig
     */
    @Override
    public AbstractGameConfig getGameConfig(Game game, Long userId) {
        var gameConfig = gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT));
        var modes = gameConfig.getModes();
        List<GameModeResponse> gameModeResponseList = new ArrayList<>();
        modes.forEach((k, v) -> gameModeResponseList.add(GameModeResponse.builder()
                .modeNumber(k)
                .priceAndScale(v.stream()
                        .map(price -> PriceAndScaleOfMode.builder()
                                .price(price)
                                .scale(Objects.nonNull(scalePositionService.findByGameTypeAndPrice(game, price)) ?
                                        scalePositionService.findByGameTypeAndPrice(game, price).getScale() : Map.of())
                                .build())
                        .collect(Collectors.toList()))
                .build())
        );
        return new ModeTypeGameConfig(gameModeResponseList, game.name());
    }

    private Map<String, String> getScale(Game game, Integer price) {
        if (Objects.isNull(price)) {
            return Map.of();
        }
        var scalePosition = scalePositionService.findByGameTypeAndPrice(game, price);
        if (Objects.isNull(scalePosition)) {
            return Map.of();
        }
        return scalePositionService.findByGameTypeAndPrice(game, price).getScale();
    }
}
