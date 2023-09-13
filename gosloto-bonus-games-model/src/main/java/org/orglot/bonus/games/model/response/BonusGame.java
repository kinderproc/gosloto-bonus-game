package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BonusGame {

  /**
   * SessionUUID
   */
  private UUID sessionUUID;

  /**
   * список позиций шкалы игры с подобранным элементом пазла
   */
  private List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList;

  public static BonusGame buildBonusGameWithSessionUUID(UUID sessionUUID) {
    return BonusGame.builder()
      .sessionUUID(sessionUUID)
      .build();
  }

  public static BonusGame buildBonusGameWithScalePositions(List<ScalePositionWithPuzzleItem> scalePositions) {
    return BonusGame.builder()
      .scalePositionWithPuzzleItemList(scalePositions)
      .build();
  }
}
