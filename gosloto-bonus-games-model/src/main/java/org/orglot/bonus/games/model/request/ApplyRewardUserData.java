package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Информация для применения награды пользователю
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplyRewardUserData {
  private Long userId;
  private String mobile;
  private UUID bonusGameSessionUUID;
  private String refillBonusDescription;
  private String refillBonusReason;
  private Integer refillBonusLifeTime;
}
