package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRule {
    /**
     * Идентификатор списания
     */
    private String currency;
    /**
     * Номер режима (Только для бонусных игр)
     */
    private Integer number;
    /**
     * Тип списываемого актива
     */
    private String paymentKind;
    /**
     * Количество списываемого виртуального актива
     */
    private Integer price;
    /**
     * Правило начисления в случае выигрыша
     */
    private List<Long> randomPrizeIds;
    /**
     * Правило начисления в случае проигрыша
     */
    private List<Long> randomRewardIds;

}
