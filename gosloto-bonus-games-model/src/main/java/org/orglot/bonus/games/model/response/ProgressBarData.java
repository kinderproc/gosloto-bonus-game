package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Информация о заполнении прогресс бара
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressBarData {
  /**
   * Уровень прогресс бара
   */
  private Integer level;
  /**
   * Значение прогресс бара при котором он заполнится
   */
  private Integer targetCount;
  /**
   * Заполненность прогресс бара
   */
  private Integer filledSteps;
  /**
   * Количество закрытий этого прогресс бара
   */
  private Integer closeCount;
}
