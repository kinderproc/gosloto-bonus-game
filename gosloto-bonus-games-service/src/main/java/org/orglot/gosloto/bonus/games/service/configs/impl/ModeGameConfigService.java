package org.orglot.gosloto.bonus.games.service.configs.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.configs.GameConfigHandler;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModeGameConfigService implements GameConfigHandler {

    private final GameConfigProperties gameConfigProperties;
    private final ScalePositionService scalePositionService;

    @Override
    public Boolean supportedGame(Game game) {
        return List.of(Game.MINESWEEPER, Game.SUPERKUZMICH, Game.LUCKY_CHARGE, Game.SWEETS_CARNIVAL).contains(game);
    }

    /**
     * Получение конфигов по типу игры из свойств сервиса (games-config)
     *
     * @param game   - тип игры
     * @param userId - не используется
     * @return ModeTypeGameConfig
     */
    @Override
    public Mono<? extends AbstractGameConfig> getGameConfig(Game game, Long userId) {
        log.info(gameConfigProperties.toString());
        return Mono.just(gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes())
                .flatMapMany(Flux::fromIterable)
                .flatMap(mode -> buildGameModeResponse(mode.getPrices(), game, mode.getId()))
                .collectList()
                .map(gameModeResponseList -> new ModeTypeGameConfig(gameModeResponseList, game.name()));
    }

    private Mono<GameModeResponse> buildGameModeResponse(List<Integer> prices, Game game, Integer mode) {
        return Flux.fromIterable(prices)
                .flatMap(price -> scalePositionService.findByGameTypeAndPrice(game, price)
                        .map(ScalePosition::getScale)
                        .defaultIfEmpty(Map.of())
                        .doOnError(error -> log.error("Error when buildGameModeResponse: {}", error.getMessage()))
                        .map(scale -> PriceAndScaleOfMode.builder()
                                .price(price)
                                .scale(scale)
                                .build()
                        ))
                .collectList()
                .map(priceAndScale -> GameModeResponse.builder().modeNumber(mode).priceAndScale(priceAndScale).build());
    }
}
