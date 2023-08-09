package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BonusGame {

  /**
   * SessionId
   */
  private Long id;

  /**
   * список позиций шкалы игры с подобранным элементом пазла
   */
  private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;

  public static BonusGame buildBonusGameWithSessionId(long sessionId) {
    return BonusGame.builder()
      .id(sessionId)
      .build();
  }

  public static BonusGame buildBonusGameWithScalePositions(List<ScalePositionWithPuzzleItem> scalePositions) {
    return BonusGame.builder()
      .scalePositionWithPuzzleItemList(scalePositions)
      .build();
  }
}
