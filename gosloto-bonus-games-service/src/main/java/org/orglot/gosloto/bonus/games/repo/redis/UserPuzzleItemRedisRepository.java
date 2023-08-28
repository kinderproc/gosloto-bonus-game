package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.config.cache.redis.properties.RedisProps;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@Slf4j
@Repository
public class UserPuzzleItemRedisRepository {
    private static final int PUZZLE_ITEM_COUNT_FOR_COMPLETED = 3;

    private final ReactiveRedisTemplate<String, PuzzleItem> gameStatisticsReactiveRedisTemplate;
    private final RedisProps properties;

    public UserPuzzleItemRedisRepository(
            @Autowired @Qualifier("shownPuzzleToUser") ReactiveRedisTemplate<String, PuzzleItem> gameStatisticsReactiveRedisTemplate,
            RedisProps properties
    ) {
        this.gameStatisticsReactiveRedisTemplate = gameStatisticsReactiveRedisTemplate;
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        log.info("init: keyName={}, ttl={}", properties.getKeyPrefix(), properties.getTtl());
    }

    public Flux<PuzzleItem> multiGet(long userId, @NonNull Game gameType, long scalePositionId) {
        var keyWith = resolveKey(userId, gameType, scalePositionId);
        var foundKeys = gameStatisticsReactiveRedisTemplate.keys(keyWith + "*");

        return foundKeys.flatMap(keys -> {
                    if (!keys.isEmpty()) {
                        return gameStatisticsReactiveRedisTemplate
                                .opsForValue()
                                .multiGet(Collections.singleton(keys))
                                .flatMapMany(Flux::fromIterable);
                    }
                    return Flux.empty();
                }
        );
    }

    /**
     * Группируем найденные элементы пазла пользователя по идентификатору пазла, чтобы удалить из хранилища полностью
     * собранные пазлы
     */
    public void clearFullyCompletedPuzzles(long userId, @NonNull Game gameType, long scalePositionId) {
        var keyWith = resolveKey(userId, gameType, scalePositionId);

        var puzzles = multiGet(userId, gameType, scalePositionId);
        puzzles.collect(Collectors.groupingBy(PuzzleItem::getPuzzleId, Collectors.toSet()))
                .map(puzSets -> {
                    log.debug("User's shown temp puzzles {}", puzSets);

                    puzSets.forEach((key, value) -> {
                        if (value.size() == PUZZLE_ITEM_COUNT_FOR_COMPLETED) {
                            value.forEach(puzzle -> remove(keyWith + puzzle.getPuzzleItemValue()));
                        }
                    });
                    return puzSets;
                }).subscribe();
    }

    public Mono<PuzzleItem> save(long userId, @NonNull Game gameType, @NonNull PuzzleItem puzzleItem) {
        return gameStatisticsReactiveRedisTemplate
                .opsForValue()
                .set(
                        resolveKey(userId, gameType, puzzleItem.getScalePositionId()) + puzzleItem.getPuzzleItemValue(),
                        puzzleItem,
                        properties.getTtl()
                )
                .map(result -> {
                    log.debug("save: result={}", result);
                    return puzzleItem;
                });
    }

    public Mono<Long> remove(String key) {
        log.debug("Remove by key {}", key);
        return gameStatisticsReactiveRedisTemplate.delete(key);
    }

    public Mono<PuzzleItem> findAll() {
        return gameStatisticsReactiveRedisTemplate
                .opsForValue()
                .get(properties.getKeyPrefix())
                .flatMap(result -> {
                    if (Objects.isNull(result)) {
                        return Mono.empty();
                    } else {
                        return Mono.just(result);
                    }
                });
    }

    private String resolveKey(long userId, @NonNull Game gameType, long scalePositionId) {
        return properties.getKeyPrefix() + userId + gameType.name() + scalePositionId;
    }

}
