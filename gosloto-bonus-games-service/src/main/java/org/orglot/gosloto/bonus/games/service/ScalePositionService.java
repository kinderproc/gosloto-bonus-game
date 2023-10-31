package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.properties.NominalProperties;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScalePositionService {

    private final ScalePositionRepository scalePositionRepository;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final PuzzleItemService puzzleItemService;
    private final NominalProperties nominalProperties;

    /**
     * Подбор пазла для всех имеющихся позиций шкалы
     * @param gameType тип игры
     * @param userId идентификатор пользователя
     * @return список позиций шкалы с подобранным элементом пазла для конкретной игры
     */
    public ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(String gameType, Long userId) {
        Game game = Game.valueOf(gameType);
        var scalePositions = scalePositionRepository.findByGameType(game).stream()
                .sorted(Comparator.comparingInt(ScalePosition::getPrice)).toList();
        List<PuzzleItem> itemsForScale = puzzleItemService.getItemsForScale(userId, game, scalePositions.size());

        List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList = new ArrayList<>();
        for (int i = 0; i < scalePositions.size(); i++) {
            ScalePosition scalePosition = scalePositions.get(i);

            ScalePositionWithPuzzleItem scalePositionWithPuzzleItem = fillScalePosition(itemsForScale, game);
            scalePositionWithPuzzleItemList.add(scalePositionWithPuzzleItem);
        }
        scalePositionWithPuzzleItemList.sort(Comparator.comparingInt(ScalePositionWithPuzzleItem::getPrice));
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

    private ScalePositionWithPuzzleItem fillScalePosition(List<PuzzleItem> possibleItems, Game game) {
        ScalePositionWithPuzzleItem item = new ScalePositionWithPuzzleItem();

        if (possibleItems != null && possibleItems.size() > 0) {
            var puzzleItem = possibleItems.get(new Random().nextInt(possibleItems.size()));
            if (Objects.isNull(puzzleItem)) {
                return new ScalePositionWithPuzzleItem();
            }
            // сеттит цену пазла на основе конфига.
            var numberPuzzle = puzzleItem.getPuzzleItemId().split("_")[1];
            nominalProperties.getNominal().keySet().forEach(key -> {
                if (Arrays.asList(key.split("-")).contains(numberPuzzle)) {
                    item.setPrice(nominalProperties.getNominal().get(key));
                    var scalePosition = scalePositionRepository.findByPriceAndGame(
                            nominalProperties.getNominal().get(key), game);
                    item.setNominalID(scalePosition.getId());
                }
            });
            item.setPuzzleItemId(puzzleItem.getPuzzleItemId());
            item.setUrl(puzzleItem.getUrl());
            possibleItems.remove(puzzleItem);
        }

        return item;
    }
}
