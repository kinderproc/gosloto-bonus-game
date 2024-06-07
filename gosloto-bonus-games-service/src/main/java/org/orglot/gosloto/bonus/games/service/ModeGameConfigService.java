package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModeGameConfigService {

    private final GameConfigProperties gameConfigProperties;
    private final ScalePositionService scalePositionService;

    /**
     * Получение конфигов по типу игры из свойств сервиса (games-config)
     *
     * @param game - тип игры
     * @return ModeTypeGameConfig
     */
    public Mono<ModeTypeGameConfig> getGameConfig(BonusGameType game) {
        return Mono.just(gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes())
                .flatMapMany(Flux::fromIterable)
                .flatMap(mode -> buildGameModeResponse(mode.getPrice(), game, mode.getId(), mode.getDescription()))
                .collectList()
                .map(gameModeResponseList -> new ModeTypeGameConfig(gameModeResponseList, game.name()));
    }

    private Mono<GameModeResponse> buildGameModeResponse(Integer price, BonusGameType game, Integer mode, String description) {
        return scalePositionService.findByGameTypeAndPrice(game, price)
                .map(ScalePosition::getScale)
                .defaultIfEmpty(Map.of())
                .doOnError(error -> log.error("Error when buildGameModeResponse: {}", error.getMessage()))
                .map(scale -> PriceAndScaleOfMode.builder()
                        .price(price)
                        .scale(scale)
                        .build()
                )
                .map(priceAndScale -> GameModeResponse.builder()
                        .description(description)
                        .modeNumber(mode)
                        .priceAndScale(List.of(priceAndScale))
                        .build()
                );
    }
}
