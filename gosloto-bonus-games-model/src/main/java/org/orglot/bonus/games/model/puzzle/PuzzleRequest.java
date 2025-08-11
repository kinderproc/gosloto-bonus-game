package org.orglot.bonus.games.model.puzzle;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * DTO для создания или обновления пазла.
 * Содержит базовые характеристики пазла, включая название, тип,
 * игровую категорию, редкость, URL изображения и приз.
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PuzzleRequest {

  /**
   * Название пазла.
   */
  @NotNull
  private String name;

  /**
   * Тип пазла.
   */
  @NotNull
  private String type;

  /**
   * Тип игры, к которой относится пазл.
   */
  @NotNull
  private String gameType;

  /**
   * Редкость пазла.
   */
  @NotNull
  private String rarity;

  /**
   * URL изображения пазла.
   */
  @NotNull
  private String url;

  /**
   * Приз за сбор пазла (в условных единицах).
   */
  @NotNull
  @Min(1)
  private Integer prize;

}
