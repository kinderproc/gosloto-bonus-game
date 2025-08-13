package org.orglot.bonus.games.model.filter.puzzle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Фильтр для поиска пазлов.
 * Критерии поиска по тексту, типу и редкости.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PuzzleFilter {

  /**
   * Строка поиска (по имени пазла).
   */
  private String searchString;

  /**
   * Тип пазла (например, тематическая категория).
   */
  private String type;

  /**
   * Редкость пазла.
   */
  private String rarity;

}
