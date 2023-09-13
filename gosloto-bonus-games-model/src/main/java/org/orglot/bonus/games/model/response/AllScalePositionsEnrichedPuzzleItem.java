package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AllScalePositionsEnrichedPuzzleItem {
    List<ScalePositionsEnrichedPuzzleItem> items;
}
