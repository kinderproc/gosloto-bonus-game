package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.app.model.ticket.TicketService;
import org.orglot.gosloto.bonus.games.config.RabbitProperties;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.bonus.games.repo.redis.UserSessionRedisRepository;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.model.invoice.InvoiceStatus;
import org.orglot.gosloto.model.invoice.repository.InvoiceRepository;
import org.orglot.gosloto.mq.message.MqObjectMessageListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameBuyPurchaseListener implements MqObjectMessageListener<BonusGameBuyPurchaseMessage> {
    private final BonusGameBuyPurchasePublisher publisher;
    private final InvoiceRepository invoiceRepository;
    private final TicketService ticketService;
    private final UserSessionService userSessionService;
    private final RabbitProperties properties;
    private final UserSessionRedisRepository userSessionRedisRepository;

    @Override
    public void onMessage(BonusGameBuyPurchaseMessage message) {
        var invoice = invoiceRepository.get(message.getInvoiceId());
        if (invoice == null) {
            log.error("onMessage: invoice is null, message={}", message);
            return;
        }
        if (!InvoiceStatus.COMPLETE.equals(invoice.getStatus()) &&
                !InvoiceStatus.ERROR.equals(invoice.getStatus())) {
            publisher.publishWithDelay(message, properties.getPurchaseDelay());
        } else {
            var tickets = ticketService.getByInvoiceId(message.getUserId(), invoice.getId(), invoice.isBonus());
            if (tickets != null && !tickets.isEmpty()) {
                UserSessionRedis userSessionRedis = userSessionRedisRepository.get(message.getSessionUUID());
                if (userSessionRedis != null) {
                    if (userSessionService.findByUUID(message.getSessionUUID()) == null) {
                        userSessionService.createUserSession(userSessionRedis, tickets.get(0).getId());
                        userSessionRedisRepository.remove(message.getSessionUUID());
                    }
                } else {
                    log.error("onMessage: Empty userSessionRedis, message={}", message);
                }
            } else {
                log.error("onMessage: tickets not found, message={}", message);
            }
        }
        userSessionRedisRepository.updateInvoiceStatus(message.getSessionUUID(), invoice.getStatus());
    }
}
