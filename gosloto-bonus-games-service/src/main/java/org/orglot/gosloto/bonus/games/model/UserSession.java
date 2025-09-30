package org.orglot.gosloto.bonus.games.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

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

    @JsonIgnore
    public List<Integer> getPlayedNumbers() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            var start = mapper.readTree(bet);
            var coupons = start.path("coupons");
            if (coupons.isArray() && coupons.size() > 0) {
                var firstCoupon = coupons.get(0);
                var played = firstCoupon.path("drawInfo").path("structured").path("played");
                List<Integer> numbers = new ArrayList<>();
                if (played.isArray()) {
                    for (JsonNode number : played) {
                        numbers.add(number.asInt());
                    }
                }
                return numbers;
            }
        } catch (Exception e) {
            log.debug("Error when parsed bet numbers {}", bet);
        }
        return Collections.emptyList();
    }
}
