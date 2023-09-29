package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScalePositionService {

    private final ScalePositionRepository scalePositionRepository;
    private final UserSessionService userSessionService;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final PuzzleItemService puzzleItemService;

    /**
     * Подбор пазла для всех имеющихся позиций шкалы
     * @param gameType тип игры
     * @param userId идентификатор пользователя
     * @return список позиций шкалы с подобранным элементом пазла для конкретной игры
     */
    public ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(String gameType, Long userId) {
        Game game = Game.valueOf(gameType);
        var scalePositions = scalePositionRepository.findByGameType(game);
        List<PuzzleItem> itemsForScale = puzzleItemService.getItemsForScale(userId, game, scalePositions.size());

        List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList = new ArrayList<>();
        for (int i = 0; i < scalePositions.size(); i++) {
            ScalePosition scalePosition = scalePositions.get(i);

            ScalePositionWithPuzzleItem scalePositionWithPuzzleItem = fillScalePosition(scalePosition, itemsForScale);
            scalePositionWithPuzzleItemList.add(scalePositionWithPuzzleItem);
        }

        userPuzzleItemRedisRepository.save(userId, game, scalePositionWithPuzzleItemList);

        return ScalePositionsEnrichedPuzzleItem.builder()
                .gameType(game.name())
                .scalePositionWithPuzzleItemList(scalePositionWithPuzzleItemList)
                .build();
    }

    public AllScalePositionsEnrichedPuzzleItem getAllScalePositionsEnrichedPuzzleItem(long userId) {
        AllScalePositionsEnrichedPuzzleItem list = new AllScalePositionsEnrichedPuzzleItem(new ArrayList<>());
        for (Game game: Game.values()) {
            list.getItems().add(this.getScalePositionsEnrichedPuzzleItem(game.name(), userId));
        }
        return list;
    }

    public List<ScalePosition> findByGameType(Game game) {
        return scalePositionRepository.findByGameType(game);
    }

    public int save(ScalePosition scalePosition) {
        return scalePositionRepository.save(scalePosition);
    }

    public ScalePosition findById(Long scalePositionId) {
        return scalePositionRepository.findById(scalePositionId);
    }

    private ScalePositionWithPuzzleItem fillScalePosition(ScalePosition scalePosition, List<PuzzleItem> possibleItems) {
        ScalePositionWithPuzzleItem item = new ScalePositionWithPuzzleItem();
        item.setPrice(scalePosition.getPrice());
        item.setNominalID(scalePosition.getId());

        if (possibleItems != null && possibleItems.size() > 0) {
            var puzzleItem = possibleItems.get(new Random().nextInt(possibleItems.size()));
            item.setPuzzleItemId(puzzleItem.getPuzzleItemId());
            item.setUrl(puzzleItem.getUrl());
            possibleItems.remove(puzzleItem);
        }

        return item;
    }
}
