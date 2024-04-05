package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.client.BonusServiceClient;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillRequest;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.ConsumeAction;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.ConsumePointsRequest;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.request.TicketItem;
import org.orglot.gosloto.bonus.client.operation.consumepoints.model.response.ConsumePointsResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

    //TODO вынести в конфиг
    private static final String PRODUCT_CODE = "29300";
    private static final String EXTERNAL_ID_POSTFIX = "bonus_game";
    private static final String EXCLUDE = "http://";

    private final BonusServiceClient bonusServiceClient;

    public ConsumePointsResponse consumePoints(String mobile, Game game, Integer price) {
        var now = new Date();
        var consumeRequest = new ConsumePointsRequest();
        consumeRequest.setAccountId(mobile);
        consumeRequest.setTimestamp(now);
        consumeRequest.setItems(List.of(TicketItem.builder()
                .productCode(PRODUCT_CODE)
                .price(Long.valueOf(price))
                .build()));
        consumeRequest.setExternalTransactionId(buildExternalTransactionId(now, mobile));
        consumeRequest.setDescription(String.valueOf(game.getCode()));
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

    public boolean refillBonus(Integer prize, String gameType, String mobile) {
        var now = new Date();
        boolean result = false;
        var request = BonusRefillRequest.builder()
                .accountId(mobile)
                .amount(prize)
                .description(Game.valueOf(gameType).getCode().toString())
                .externalId(buildExternalTransactionId(now, mobile))
                .reason(BonusRefillReason.ZBONUS_SHOP)
                .build();
        try {
            result = bonusServiceClient.bonusRefillOperations().refill(request);
        } catch (Exception ex) {
            var message = Optional.ofNullable(ex.getMessage()).filter(t -> !t.contains(EXCLUDE)).orElse(null);
            log.error("Error while refill points {}, request {}", message, request);
            return false;
        }
        return result;
    }

    private String buildExternalTransactionId(Date date, String mobile) {
        return mobile + date + EXTERNAL_ID_POSTFIX;
    }
}
