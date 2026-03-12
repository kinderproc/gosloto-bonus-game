package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRuleEntity {
  /**
   * Мнемоника игры
   */
  private String mnemonic;
  /**
   * Идентификатор списания
   */
  private String paymentId;
  /**
   * Номер режима (Только для бонусных игр)
   */
  private Integer mode;
  /**
   * Тип списываемого актива
   */
  private String paymentKind;
  /**
   * Количество списываемого виртуального актива
   */
  private String paymentValue;
  /**
   * Правило начисления в случае выигрыша
   */
  private List<Long> winRewardRuleIds;
  /**
   * Правило начисления в случае проигрыша
   */
  private List<Long> loseRewardRuleIds;

  private Boolean visualizations;

  private List<Long> visualisationRewardRuleIds;

  private Integer visualisationProgressBarSteps;
}
