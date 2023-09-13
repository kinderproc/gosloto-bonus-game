package org.orglot.gosloto.bonus.games.api;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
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

    /**
     * Подбор элемента пазла для каждой позиции шкалы конкретной игры, учитывая приобретенные и просмотренные элементы пазла пользователем
     *
     * @param gameType тип бонусной игры
     * @param userId идентификатор пользователя
     * @return список позиций шкалы (для конкретной игры для конкретного пользователя) с подобранным элементом пазла для каждой позиции
     */
    @GetMapping("/enriched-puzzle-item")
    public ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(@RequestParam(value = "gameType") @NonNull String gameType,
                                                                                @RequestParam("userId") long userId) {
        return scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);
    }

    @GetMapping("/api/v1/scale-positions/all-enriched-puzzle-item")
    public AllScalePositionsEnrichedPuzzleItem getAllScalePositionsEnrichedPuzzleItem(@RequestParam("userId") long userId) {
        return scalePositionService.getAllScalePositionsEnrichedPuzzleItem(userId);
    }

}
