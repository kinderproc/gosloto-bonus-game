package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.app.model.shop.games.instant.createsession.mq.CreateSessionMessage;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.bonus.games.repo.redis.UserSessionRedisRepository;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.orglot.gosloto.mq.message.MqObjectMessageListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreateSessionListener implements MqObjectMessageListener<CreateSessionMessage> {
    private final UserSessionService userSessionService;
    private final UserSessionRedisRepository userSessionRedisRepository;
    private final LogRepository logRepository;

    @Override
    public void onMessage(CreateSessionMessage message) {
        log.info("onMessage: message={}", message);
        try {
            if (message.getSessionUuid() != null) {
                UserSessionRedis userSessionRedis = userSessionRedisRepository.get(message.getUserId(),
                        UUID.fromString(message.getSessionUuid()));
                if (userSessionRedis != null) {
                    if (userSessionService.findByUUID(userSessionRedis.getUuid()) == null) {
                        userSessionService.createUserSession(userSessionRedis, message.getTicketId());
                        logRepository.log(new NewBonusGameSessionMessage(userSessionRedis.getUuid(), userSessionRedis.getGameType(),
                                userSessionRedis.getPrice(), null, userSessionRedis.getUserId(),
                                NewBonusGameSessionMessage.SessionState.CREATE));
                    }
                } else {
                    log.error("onMessage: Empty userSessionRedis, message={}", message);
                }
            } else {
                log.error("onMessage: session is null; message = {}", message);
            }
        } catch (Exception e) {
            log.error("onMessage: message = {}", message, e);
        }

    }
}
