package org.orglot.bonus.games.model.filter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageFilterSimple {

  @Min(1)
  private int page = 1;

  @Min(1)
  @Max(100)
  private int size = 100;

}
