package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.AllArgsConstructor;
import org.orglot.gosloto.mq.DefaultMessageHeaders;
import org.orglot.gosloto.mq.MessageProducer;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class BonusGameBuyPurchasePublisher {
    private final MessageProducer messageProducer;

    public void publish(BonusGameBuyPurchaseMessage message) {
        this.doPublish(message, 0);
    }

    public void publishWithDelay(BonusGameBuyPurchaseMessage message, int delayMillis) {
        this.doPublish(message, delayMillis);
    }

    private void doPublish(BonusGameBuyPurchaseMessage message, int delayMillis) {
        DefaultMessageHeaders headers = new DefaultMessageHeaders("queue:" + BonusGameBuyPurchaseMessage.TYPE_NAME);
        if (delayMillis > 0) {
            headers.setDelay(delayMillis);
        }
        this.messageProducer.send(message, headers);
    }
}
