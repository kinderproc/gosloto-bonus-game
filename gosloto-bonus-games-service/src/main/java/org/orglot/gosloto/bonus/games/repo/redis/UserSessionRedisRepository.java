package org.orglot.gosloto.bonus.games.repo.redis;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.model.invoice.InvoiceStatus;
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

    public void updateInvoiceStatus(UUID sessionUUID, InvoiceStatus status) {
        UserSessionRedis.InvoiceStatus forUpdate = null;
        if (status != null) {
            if (status == InvoiceStatus.NEW) {
                forUpdate = UserSessionRedis.InvoiceStatus.NEW;
            } else if (status == InvoiceStatus.REGISTERED) {
                forUpdate = UserSessionRedis.InvoiceStatus.REGISTERED;
            } else if (status == InvoiceStatus.PENDING) {
                forUpdate = UserSessionRedis.InvoiceStatus.PENDING;
            } else if (status == InvoiceStatus.COMPLETE) {
                forUpdate = UserSessionRedis.InvoiceStatus.COMPLETE;
            } else if (status == InvoiceStatus.ERROR) {
                forUpdate = UserSessionRedis.InvoiceStatus.ERROR;
            }
        }
        if (forUpdate != null) {
            var redisSession = this.get(sessionUUID);
            if (redisSession != null && redisSession.getInvoiceStatus().ordinal() < forUpdate.ordinal()) {
                redisSession.setInvoiceStatus(forUpdate);
                this.save(sessionUUID, redisSession);
            }
        }
    }

    public void remove(UUID sessionUUID) {
        userSessionCache.remove(resolveKey(sessionUUID));
    }

    private String resolveKey(UUID uuid) {
        return "bonus-game-user-session-" + uuid.toString();
    }
}
