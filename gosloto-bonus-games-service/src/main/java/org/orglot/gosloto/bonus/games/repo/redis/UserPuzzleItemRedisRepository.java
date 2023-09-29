package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.gosloto.bonus.games.config.cache.redis.properties.RedisProps;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.List;
import javax.annotation.PostConstruct;

@Slf4j
@Repository
public class UserPuzzleItemRedisRepository {
    private static final int PUZZLE_ITEM_COUNT_FOR_COMPLETED = 3;

    private final KeyValueCache<String, List<ScalePositionWithPuzzleItem>> scalePositionCache;
    private final RedisProps properties;

    public UserPuzzleItemRedisRepository(@Qualifier("shownPuzzleToUser")
                                                 KeyValueCache<String, List<ScalePositionWithPuzzleItem>> scalePositionCache,
                                         RedisProps properties) {
        this.scalePositionCache = scalePositionCache;
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        log.info("init: keyName={}, ttl={}", properties.getKeyPrefix(), properties.getTtl());
    }

    public void save(Long userId, Game game, List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList) {
        scalePositionCache.put(resolveKey(userId, game), scalePositionWithPuzzleItemList, properties.getTtl());
    }

    public List<ScalePositionWithPuzzleItem> get(Long userId, Game game) {
        return scalePositionCache.get(resolveKey(userId, game));
    }

    private String resolveKey(long userId, @NonNull Game gameType) {
        return properties.getKeyPrefix() + userId + "-" + gameType.name();
    }
}
