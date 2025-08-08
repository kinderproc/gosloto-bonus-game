package org.orglot.bonus.games.model.filter.puzzle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.orglot.bonus.games.model.filter.PageFilterSimple;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PuzzleFilter extends PageFilterSimple {

  private String searchString;

  private String type;

  private String rarity;

}
