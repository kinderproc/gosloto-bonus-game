package org.orglot.bonus.games.model.puzzle;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PuzzleRequest {

  @NotNull
  private String name;

  @NotNull
  private String type;

  @NotNull
  private String gameType;

  @NotNull
  private String rarity;

  @NotNull
  private String url;

  @NotNull
  @Min(1)
  private Integer prize;

}
