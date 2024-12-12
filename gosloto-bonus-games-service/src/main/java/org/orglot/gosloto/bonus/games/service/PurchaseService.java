package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.client.BonusServiceClient;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillRequest;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.ConsumeAction;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.ConsumePointsRequest;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.TicketItem;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.response.ConsumePointsResponse;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

    //TODO вынести в конфиг
    private static final String PRODUCT_CODE = "29300";
    private static final String EXCLUDE = "http://";
    private static final int COEFFICIENT = 100;
    private static final String ACCRUE_POSTFIX = "_ACCRUE";
    private static final String CONSUME_POSTFIX = "_CONSUME";

    private final BonusServiceClient bonusServiceClient;

    public ConsumePointsResponse consumePoints(String mobile, BonusGameType game, Integer price, UUID uuid) {
        var now = new Date();
        var consumeRequest = new ConsumePointsRequest();
        consumeRequest.setAccountId(mobile);
        consumeRequest.setTimestamp(now);
        consumeRequest.setItems(List.of(TicketItem.builder()
                .productCode(PRODUCT_CODE)
                .price(Long.valueOf(price) * COEFFICIENT)
                .build()));
        consumeRequest.setExternalTransactionId(uuid.toString() + CONSUME_POSTFIX);
        consumeRequest.setDescription(game.name());
        consumeRequest.setAction(ConsumeAction.PAY);
        ConsumePointsResponse consumeResponse;
        try {
            consumeResponse = bonusServiceClient.consumePointsOperations().consumePoints(consumeRequest).block();
        } catch (Exception ex) {
            var message = Optional.ofNullable(ex.getMessage()).filter(t -> !t.contains(EXCLUDE)).orElse(null);
            log.error("Error while consume points {}, request {}", message, consumeRequest);
            return new ConsumePointsResponse(null, null, null, null, null,
                    null, null, 0, "Error while sending consume points " + message);
        }
        return consumeResponse;
    }

    public boolean refillBonus(Integer prize, String refillReason, String mobile, UUID uuid, Integer lifeTimeMonths,
                               Integer lifeTimeDays, String refillDescription) {
        boolean result;
        var request = BonusRefillRequest.builder()
                .accountId(mobile)
                .amount(prize * COEFFICIENT)
                .description(Objects.isNull(refillDescription) ? "" : refillDescription)
                .externalId((Objects.isNull(uuid) ? UUID.randomUUID().toString() : uuid.toString()) + ACCRUE_POSTFIX)
                .reason(BonusRefillReason.valueOf(refillReason))
                .lifetimeMonths(determineMonth(lifeTimeMonths, lifeTimeDays))
                .lifetimeDays(Objects.isNull(lifeTimeDays) ? 0 : lifeTimeDays)
                .build();
        try {
            result = bonusServiceClient.bonusRefillOperations().refill(request);
        } catch (Exception ex) {
            var message = Optional.ofNullable(ex.getMessage()).filter(t -> !t.contains(EXCLUDE)).orElse(null);
            log.error("Error while refill points {}, request {}", message, request, ex);
            return false;
        }
        return result;
    }

    private Integer determineMonth(Integer month, Integer days) {
        if (month == null || month == 0) {
            if (days != null && days > 0) {
                return -1;
            }
            return 0;
        }
        return month;
    }
}
