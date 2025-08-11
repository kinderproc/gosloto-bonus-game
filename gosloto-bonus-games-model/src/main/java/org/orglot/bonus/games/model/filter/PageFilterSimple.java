package org.orglot.bonus.games.model.filter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * Модель фильтра с параметрами постраничной навигации.
 * Используется в качестве родительского класса для фильтров,
 * чтобы задать ограничения на номер страницы и размер выборки.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageFilterSimple {

  /**
   * Номер страницы (начиная с 1).
   */
  @Min(1)
  private int page = 1;

  /**
   * Количество элементов на странице (от 1 до 100).
   */
  @Min(1)
  @Max(100)
  private int size = 100;

}
