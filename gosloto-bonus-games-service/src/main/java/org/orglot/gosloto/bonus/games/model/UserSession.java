package org.orglot.gosloto.bonus.games.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.LotteryDrawInfo;
import org.orglot.gosloto.bonus.games.mapper.LotteryMapper;
import org.orglot.gosloto.bonus.games.service.BetDataService;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.orglot.gosloto.bonus.games.service.game.process.impl.LotteryGameProcessService.BET_COUPONS_TYPE_REF;

/**
 * Сессия игры пользователя
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Slf4j
public class UserSession {
    private UUID uuid;
    /**
     * идентификатор пользователя
     */
    private Long userId;
    /**
     * тип игры
     */
    private String gameType;
    /**
     * статус
     */
    private SessionState sessionState;
    /**
     * Выигрыш (рассчитывается при покупке)
     */
    private List<Integer> prize;
    /**
     * Сумма приза на текущем шаге (только для STEP игр, номер режима = номер шага)
     */
    private Integer lastPrize;
    /**
     * Ставка пользователя (json)
     */
    private String bet;
    /**
     * идентификатор транзакции в SAP
     */
    private String sapTransactionId;
    /**
     * дата создания
     */
    private Instant createDate;
    /**
     * дата обновления
     */
    private Instant updateDate;
    /**
     * тип подключения
     */
    private String platform;
    /**
     * операционная система
     */
    private String os;
    /**
     * VIP уровень пользователя
     */
    private String vipLevel;
    /**
     * Тип оплаты
     */
    private String paymentKind;
    /**
     * Код валюты если paymentKind=CURRENCY
     */
    private String paymentId;

    @JsonIgnore
    public List<Integer> getPlayedNumbers() {
        try {
            var betData = BetDataService.fromJsonBetData(bet, BetDataService.BET_DATA_TYPE_REF);
            var coupons = BetDataService.fromJsonBetDataElement(betData.get("coupons"), BET_COUPONS_TYPE_REF);
            if (coupons != null && !coupons.isEmpty()) {
                var firstCoupon = coupons.get(0);
                if (firstCoupon.getDrawInfo() != null) {
                    LotteryDrawInfo drawInfo = LotteryMapper.MAPPER.toLotteryDrawInfo(firstCoupon.getDrawInfo());
                    return drawInfo.getPlayed() != null ? drawInfo.getPlayed() : Collections.emptyList();
                }
            }
        } catch (Exception e) {
            log.debug("Cant parse bet data for getPlayedNumbers(): {}", e.getMessage());
        }
        return Collections.emptyList();
    }
}
