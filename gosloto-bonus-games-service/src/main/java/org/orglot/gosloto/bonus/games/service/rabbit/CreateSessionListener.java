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

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@Deprecated
@RequiredArgsConstructor
public class CreateSessionListener implements MqObjectMessageListener<CreateSessionMessage> {
    private final UserSessionService userSessionService;
    private final UserSessionRedisRepository userSessionRedisRepository;
    private final LogRepository logRepository;

    @Deprecated(since = "Пока не удаляю, будет необходим при переходе на логику оплат в рамках общей логики")
    @Override
    public void onMessage(CreateSessionMessage message) {
        log.info("onMessage: message={}", message);
        try {
            if (Objects.nonNull(message.getSessionUuid())) {
                UserSessionRedis userSessionRedis = userSessionRedisRepository.get(message.getUserId(),
                        UUID.fromString(message.getSessionUuid()));
                if (Objects.nonNull(userSessionRedis)) {
                    if (Objects.isNull(userSessionService.findByUUID(userSessionRedis.getUuid()))) {
                        userSessionService.createUserSession(userSessionRedis, message.getTicketId());
                        logRepository.log(new NewBonusGameSessionMessage(userSessionRedis.getGameType(),
                                userSessionRedis.getPrice(), null, NewBonusGameSessionMessage.SessionState.CREATE));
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
