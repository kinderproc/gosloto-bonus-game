package org.orglot.gosloto.bonus.games.service.configs.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.config.AbstractGameConfig;
import org.orglot.bonus.games.model.response.config.PuzzleTypeGameConfig;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.configs.GameConfigHandler;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PuzzleGameConfigService implements GameConfigHandler {

    private final ScalePositionService scalePositionService;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;

    @Override
    public Boolean supportedGame(Game game) {
        return List.of().contains(game);
    }

    /**
     * Метод для получения позиции шкалы и элементы пазла,
     * связанные с указанным типом игры и идентификатором пользователя.
     *
     * @param game тип игры
     * @param userId   идентификатор пользователя
     * @return объект PuzzleTypeGameConfig
     */
    @Override
    public Mono<? extends AbstractGameConfig> getGameConfig(Game game, Long userId) {
        return userPuzzleItemRedisRepository.get(userId, game)
                .map(cached -> new PuzzleTypeGameConfig(cached, game.name()))
                .switchIfEmpty(Mono.defer(() -> buildPuzzleTypeGameConfig(game, userId)))
                .doOnError(error -> log.error("Error when getGameConfig: {}", error.getMessage()));
    }

    private Mono<? extends PuzzleTypeGameConfig> buildPuzzleTypeGameConfig(Game game, Long userId) {
        return scalePositionService.getScalePositionsEnrichedPuzzleItem(game.name(), userId)
                .map(scalePositionsEnrichedPuzzleItem -> scalePositionsEnrichedPuzzleItem.getScalePositionWithPuzzleItemList()
                        .stream()
                        .sorted(Comparator.comparingInt(ScalePositionWithPuzzleItem::getPrice))
                        .toList())
                .map(sortedList -> new PuzzleTypeGameConfig(sortedList, game.name()));
    }

}
