package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Slf4j
@Repository
public class UserSessionRedisRepository {
    private final KeyValueCache<String, UserSessionRedis> userSessionCache;

    public UserSessionRedisRepository(@Qualifier("userSessionCache")
                                                 KeyValueCache<String, UserSessionRedis> userSession) {
        this.userSessionCache = userSession;
    }

    public void save(Long userId, UUID sessionUUID, UserSessionRedis session) {
        userSessionCache.put(resolveKey(userId, sessionUUID), session);
    }

    public UserSessionRedis get(Long userId, UUID sessionUUID) {
        return userSessionCache.get(resolveKey(userId, sessionUUID));
    }

    public void remove(Long userId, UUID sessionUUID) {
        userSessionCache.remove(resolveKey(userId, sessionUUID));
    }

    private String resolveKey(Long userId, UUID uuid) {
        return "bonus-game-user-" + userId + "-session-" + uuid.toString();
    }
}
