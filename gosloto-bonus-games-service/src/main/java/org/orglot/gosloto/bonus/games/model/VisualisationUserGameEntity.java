package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VisualisationUserGameEntity {

  /**
   * Идентификатор записи
   */
  private Long id;

  /**
   * Идентификатор сессии
   */
  private String sessionId;

  /**
   * Название игры
   */
  private String gameType;

  /**
   * Идентификатор пользователя
   */
  private Long userId;

  /**
   * Идентификатор тиража
   */
  private Long drawId;

  /**
   * Комбинация билета
   */
  private String combinations;

  /**
   * Ячейки с призами
   */
  private String cellRewards;

  /**
   * Статус
   */
  private String status;

  /**
   * Дата создания
   */
  private Date createdDate;

  /**
   * Начисленные награды
   */
  private String rewards;
}
