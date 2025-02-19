package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Элемент справочника редкости
 */
@Getter
@AllArgsConstructor
public class DictionaryItem {
  /**
   * Ключ
   */
  private String key;
  /**
   * Наименование
   */
  private String title;
  /**
   * Порядковый номер
   */
  private Long order;
}
