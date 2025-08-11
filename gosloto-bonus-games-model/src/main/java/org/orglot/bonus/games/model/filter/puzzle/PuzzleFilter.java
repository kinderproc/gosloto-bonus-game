package org.orglot.bonus.games.model.filter.puzzle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.filter.PageFilterSimple;

/**
 * Фильтр для поиска пазлов.
 * Наследует параметры постраничной навигации от PageFilterSimple
 * и добавляет критерии поиска по тексту, типу и редкости.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PuzzleFilter extends PageFilterSimple {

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
