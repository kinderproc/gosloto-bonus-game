package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.gosloto.bonus.games.config.cache.redis.properties.RedisProps;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import javax.annotation.PostConstruct;

@Slf4j
@Repository
public class UserPuzzleItemRedisRepository {
    private final ReactiveRedisTemplate<String, List<ScalePositionWithPuzzleItem>> scalePositionCache;
    private final RedisProps properties;

    public UserPuzzleItemRedisRepository(@Qualifier("shownPuzzleToUser")
                                         ReactiveRedisTemplate<String, List<ScalePositionWithPuzzleItem>> scalePositionCache,
                                         RedisProps properties) {
        this.scalePositionCache = scalePositionCache;
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        log.info("init: keyName={}, ttl={}", properties.getKeyPrefix(), properties.getTtl());
    }

    public void save(Long userId, BonusGameType game, List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList) {
        scalePositionCache.opsForValue().set(resolveKey(userId, game), scalePositionWithPuzzleItemList, Duration.ofDays(30)).subscribe();
    }

    public Mono<List<ScalePositionWithPuzzleItem>> get(Long userId, BonusGameType game) {
        return scalePositionCache.opsForValue().get(resolveKey(userId, game));
    }

    private String resolveKey(long userId, @NonNull BonusGameType gameType) {
        return properties.getKeyPrefix() + userId + "-" + gameType.name();
    }
}
