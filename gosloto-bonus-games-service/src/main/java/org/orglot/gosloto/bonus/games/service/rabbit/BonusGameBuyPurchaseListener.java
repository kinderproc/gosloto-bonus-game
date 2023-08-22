package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.app.model.ticket.TicketService;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.model.invoice.InvoiceStatus;
import org.orglot.gosloto.model.invoice.repository.InvoiceRepository;
import org.orglot.gosloto.mq.message.MqObjectMessageListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameBuyPurchaseListener implements MqObjectMessageListener<BonusGameBuyPurchaseMessage> {
    private final BonusGameBuyPurchasePublisher publisher;
    private final InvoiceRepository invoiceRepository;
    private final TicketService ticketService;
    private final UsersSessionsRepository sessionsRepository;

    @Value("${rabbit.bonus.game.buy.purchase.delay}")
    private Integer delay;

    @Override
    public void onMessage(BonusGameBuyPurchaseMessage message) {
        var invoice = invoiceRepository.get(message.getInvoiceId());
        if (invoice == null) {
            log.error("onMessage: invoice is null, message={}", message);
            return;
        }
        if (!InvoiceStatus.COMPLETE.equals(invoice.getStatus())) {
            publisher.publishWithDelay(message, delay);
        } else {
            var tickets = ticketService.getByInvoiceId(message.getUserId(), invoice.getId(), invoice.isBonus());
            if (tickets != null && !tickets.isEmpty()) {
                sessionsRepository.updateUserSessionTicket(message.getSessionId(), tickets.get(0).getId());
            } else {
                log.error("onMessage: tickets not found, message={}", message);
            }
        }
    }
}
