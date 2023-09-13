package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import org.orglot.gosloto.mq.DefaultMessageHeaders;
import org.orglot.gosloto.mq.MessageProducer;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BonusGameBuyRegistrationPublisher {
    private final MessageProducer messageProducer;

    public void publish(BonusGameBuyRegistrationMessage message) {
        this.doPublish(message, 0);
    }

    public void publishWithDelay(BonusGameBuyRegistrationMessage message, int delayMillis) {
        this.doPublish(message, delayMillis);
    }

    private void doPublish(BonusGameBuyRegistrationMessage message, int delayMillis) {
        DefaultMessageHeaders headers = new DefaultMessageHeaders("queue:" + BonusGameBuyRegistrationMessage.TYPE_NAME);
        if (delayMillis > 0) {
            headers.setDelay(delayMillis);
        }
        this.messageProducer.send(message, headers);
    }
}
