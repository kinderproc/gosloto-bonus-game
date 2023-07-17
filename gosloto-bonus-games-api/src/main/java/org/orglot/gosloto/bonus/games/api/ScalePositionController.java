package org.orglot.gosloto.bonus.games.api;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/scale-positions")
public class ScalePositionController {

    private final ScalePositionService scalePositionService;

    @GetMapping("/enriched-puzzle-item")
    public ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(@RequestParam(value = "gameType") String gameType,
                                                                                @RequestParam("userId") long userId) {
        return scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);
    }

}
