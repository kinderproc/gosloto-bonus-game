package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.ticket.client.TicketServiceClient;
import org.orglot.gosloto.bonus.games.config.RabbitProperties;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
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
    private final TicketServiceClient ticketService;
    private final UsersSessionsRepository sessionsRepository;
    private final RabbitProperties properties;

    @Override
    public void onMessage(BonusGameBuyPurchaseMessage message) {
        var invoice = invoiceRepository.get(message.getInvoiceId());
        if (invoice == null) {
            log.error("onMessage: invoice is null, message={}", message);
            return;
        }
        if (!InvoiceStatus.COMPLETE.equals(invoice.getStatus())) {
            publisher.publishWithDelay(message, properties.getPurchaseDelay());
        } else {
            var tickets = ticketService.queryOperations().getByInvoiceId(
                    message.getUserId(),
                    invoice.getId(),
                    invoice.isBonus());
            if (tickets != null && !tickets.isEmpty()) {
                sessionsRepository.updateUserSessionTicket(message.getSessionUUID(), tickets.get(0).getId());
            } else {
                log.error("onMessage: tickets not found, message={}", message);
            }
        }
    }
}
