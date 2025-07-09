package org.orglot.gosloto.bonus.games.service.strategy.model;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Accessors(chain = true)
public class BetCoupon {

  /**
   * Игровая комбинация
   */
  private List<Integer> combination;

  /**
   * Игровая комбинация по дополнительным полям
   */
  private List<Integer> extraCombination;

  /**
   * Ставка на четность
   */
  private String parity;

  /**
   * Данные тиража
   */
  private DrawInfo drawInfo;
}
