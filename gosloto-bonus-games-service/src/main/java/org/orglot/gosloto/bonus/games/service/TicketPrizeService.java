package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.ticket.client.TicketServiceClient;
import org.oglot.gosloto.ticket.common.model.TicketDTO;
import org.oglot.gosloto.ticket.common.model.ticket.TicketHelper;
import org.orglot.gosloto.app.model.shop.terminal.TerminalIdResolver;
import org.orglot.gosloto.commons.Origin;
import org.orglot.gosloto.game.GameType;
import org.orglot.gosloto.game.betdata.BetDataFactory;
import org.orglot.gosloto.game.games.instant.InstantGameBetData;
import org.orglot.gosloto.game.games.instant.SimpleInstantBetData;
import org.orglot.gosloto.model.transfer.TransferSource;
import org.orglot.gosloto.payout.client.batch.PayoutClient;
import org.orglot.gosloto.payout.models.grpc.PayoutStatusGrpc;
import org.orglot.gosloto.tcp.TcpTransactionInfo;
import org.orglot.gosloto.tcp.client.instant.InstantGame;
import org.orglot.gosloto.transfer.DestinationDescriptor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketPrizeService {
    private static final ObjectMapper OM = new ObjectMapper();
    private static final long MAX_PRIZE_TO_TRANSFER = 100 * 1000;

    private final PayoutClient payoutClient;
    private final TicketServiceClient ticketService;
    private final InstantGame lotosInstantGame;

    public boolean transferTicketPrize(TicketDTO ticket, String mobile, Origin origin) {
        stopPlay(ticket, mobile);
        long prize = ticket.getPrize();
        if (prize > MAX_PRIZE_TO_TRANSFER) {
            log.warn(String.format("Ticket#%s. Prize is too high to transfer it automatically.", ticket.getId()));
            return false;
        }
        TransferSource transferSource = TransferSource.SITE_MANUAL;
        if (origin != null && origin.isApi()) {
            transferSource = TransferSource.API;
        }

        var result = payoutClient.payout(
                ticket.getUserId(),
                0L,
                0L,
                ticket.getId(),
                GameType.valueOf(ticket.getGameType()).isBonus(),
                ticket.getMobile(),
                ticket.getEmail(),
                transferSource.name(),
                DestinationDescriptor.wallet(),
                "", "", ""
        );

        return !PayoutStatusGrpc.ERROR.equals(result.getStatus());
    }

    private void stopPlay(TicketDTO ticket, String mobile) {
        if (!SimpleInstantBetData.MULTISTEP_GAMES.containsKey(GameType.valueOf(ticket.getGameType()))) {
            return;
        }
        InstantGameBetData betData = (InstantGameBetData) TicketHelper.getTicketData(ticket);
        if (betData.getInstantState().contains(-1)) {
            long ticketId = ticket.getId();
            int terminalId = TerminalIdResolver.INSTANT_TERMINAL_ID;
            long uniqueId = ticket.getUniqueId();
            TcpTransactionInfo transactionInfo = new TcpTransactionInfo(ticketId, ticketId, terminalId, mobile);
            betData = lotosInstantGame.stop(transactionInfo, uniqueId, betData);
        }
        setTicketPrize(ticket, betData);
        ticket.setData(BetDataFactory.toBetDataString(betData));
        ticketService.ticketOperations().updateInstanceState(ticket);
    }

    @SneakyThrows
    private void setTicketPrize(TicketDTO ticket, InstantGameBetData newBetData) {
        List<Long> prizes = new ArrayList<>();
        if (newBetData.hasPrize()) {
            prizes.add((long) newBetData.getPrize());
            ticket.setTicketPrizes(OM.writeValueAsString(Map.of("0", newBetData.getPrize())));
        }
        ticket.setPrize(newBetData.getPrize());
        ticket.setPrizeList(prizes);
        updateTicketStatus(ticket);
        log.warn(String.format("opened ticket[uniqueId=%s], prize=%s", ticket.getUniqueId(), newBetData.getPrize()));
    }

    private void updateTicketStatus(TicketDTO ticket) {
        Date now = Calendar.getInstance().getTime();
        ticket.setWaitExpirationDate(now);
    }

}
