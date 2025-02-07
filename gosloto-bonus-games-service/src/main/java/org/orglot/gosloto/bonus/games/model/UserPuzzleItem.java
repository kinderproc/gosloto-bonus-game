package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Информация о пазле пользователя
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPuzzleItem {
  /**
   * Идентификатор
   */
  private Long id;
  /**
   * Идентификатор пазла
   */
  private Long puzzleId;
  /**
   * Идентификатор пользователя
   */
  private Long userId;
  /**
   * Идентификатор элемента пазла
   */
  private Long puzzleItemId;
  /**
   * Дата создания записи
   */
  private Instant createDate;

  public static UserPuzzleItem build(Long userId, Long puzzleId, Long puzzleItemId) {
    return UserPuzzleItem.builder()
        .userId(userId)
        .puzzleId(puzzleId)
        .puzzleItemId(puzzleItemId)
        .build();
  }

}
