package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.config.RabbitProperties;
import org.orglot.gosloto.bonus.games.repo.redis.UserSessionRedisRepository;
import org.orglot.gosloto.model.invoice.InvoiceStatus;
import org.orglot.gosloto.mq.message.MqObjectMessageListener;
import org.orglot.gosloto.purchase.client.PurchaseClient;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameBuyRegistrationListener implements MqObjectMessageListener<BonusGameBuyRegistrationMessage> {
    private final PurchaseClient purchaseClient;
    private final BonusGameBuyRegistrationPublisher regPublisher;
    private final BonusGameBuyPurchasePublisher purchPublisher;
    private final RabbitProperties properties;
    private final UserSessionRedisRepository userSessionRedisRepository;

    @Override
    public void onMessage(BonusGameBuyRegistrationMessage message) {
        var req = purchaseClient.invoiceRegistrationRequestOps().get(message.getRequestId(), message.getMobile());
        if (req == null) {
            log.warn("onMessage: req not found for message {}", message);
        } else {
            switch (req.getStatus()) {
                case NEW -> regPublisher.publishWithDelay(message, properties.getRegistrationDelay());
                case ERROR -> {
                    log.error("onMessage: req error on message {}", message);
                    userSessionRedisRepository.updateInvoiceStatus(message.getSessionUUID(), InvoiceStatus.ERROR);
                }
                case OK -> purchPublisher.publishWithDelay(new BonusGameBuyPurchaseMessage(req.getInvoiceId(), message.getUserId(),
                        message.getMobile(), message.getSessionUUID()), properties.getRegistrationDelay());
                default -> log.warn("onMessage: unknown status {}", req.getStatus());
            }
        }
    }
}
