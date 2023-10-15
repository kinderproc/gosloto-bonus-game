package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Repository
public class UserSessionRedisRepository {
    private final ReactiveRedisTemplate<String, UserSessionRedis> redisTemplate;

    public UserSessionRedisRepository(@Qualifier("userSessionCache")
                                              ReactiveRedisTemplate<String, UserSessionRedis> userSession) {
        this.redisTemplate = userSession;
    }

    public void save(Long userId, UUID sessionUUID, UserSessionRedis session) {
        redisTemplate.opsForValue().set(resolveKey(userId, sessionUUID), session, Duration.ofDays(2)).subscribe();
    }

    public UserSessionRedis get(Long userId, UUID sessionUUID) {
        return redisTemplate.opsForValue().get(resolveKey(userId, sessionUUID)).block();
    }

    public void remove(Long userId, UUID sessionUUID) {
        redisTemplate.opsForValue().delete(resolveKey(userId, sessionUUID)).subscribe();
    }

    private String resolveKey(Long userId, UUID uuid) {
        return userId + "-session-" + uuid.toString();
    }
}
