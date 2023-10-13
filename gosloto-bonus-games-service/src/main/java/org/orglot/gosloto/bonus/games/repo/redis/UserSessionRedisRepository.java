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

    public void save(UUID sessionUUID, UserSessionRedis session) {
        userSessionCache.put(resolveKey(sessionUUID), session);
    }

    public UserSessionRedis get(UUID sessionUUID) {
        return userSessionCache.get(resolveKey(sessionUUID));
    }

    public void remove(UUID sessionUUID) {
        userSessionCache.remove(resolveKey(sessionUUID));
    }

    private String resolveKey(UUID uuid) {
        return "bonus-game-user-session-" + uuid.toString();
    }
}
