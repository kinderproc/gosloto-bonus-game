package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScalePositionService {

    private final ScalePositionRepository scalePositionRepository;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final PuzzleItemService puzzleItemService;

    /**
     * Подбор пазла для всех имеющихся позиций шкалы
     *
     * @param gameType тип игры
     * @param userId   идентификатор пользователя
     * @return список позиций шкалы с подобранным элементом пазла для конкретной игры
     */
    public Mono<ScalePositionsEnrichedPuzzleItem> getScalePositionsEnrichedPuzzleItem(String gameType, Long userId) {
        return scalePositionRepository.findByGameType(BonusGameType.valueOf(gameType))
                .map(scalePositions -> scalePositions.stream()
                        .sorted(Comparator.comparingInt(ScalePosition::getPrice)).toList())
                .flatMap(scalePositions -> toScalePositionWithPuzzleItemList(scalePositions, userId, gameType))
                .map(scalePositionWithPuzzleItemList -> {
                    userPuzzleItemRedisRepository.save(userId, BonusGameType.valueOf(gameType), scalePositionWithPuzzleItemList);
                    return ScalePositionsEnrichedPuzzleItem.builder()
                            .gameType(gameType)
                            .scalePositionWithPuzzleItemList(scalePositionWithPuzzleItemList)
                            .build();
                });

    }

    private Mono<List<ScalePositionWithPuzzleItem>> toScalePositionWithPuzzleItemList(List<ScalePosition> scalePositions, Long userId,
                                                                                      String gameType) {
        return puzzleItemService.getItemsForScale(userId, BonusGameType.valueOf(gameType))
                .map(itemsForScale -> {
                    List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList = new ArrayList<>();
                    for (ScalePosition scalePosition : scalePositions) {
                        ScalePositionWithPuzzleItem scalePositionWithPuzzleItem = fillScalePosition(scalePosition, itemsForScale);
                        if (Objects.nonNull(scalePositionWithPuzzleItem)) {
                            scalePositionWithPuzzleItemList.add(scalePositionWithPuzzleItem);
                        }
                    }
                    scalePositionWithPuzzleItemList.sort(Comparator.comparingInt(ScalePositionWithPuzzleItem::getPrice));
                    return scalePositionWithPuzzleItemList;
                });
    }

    public Mono<AllScalePositionsEnrichedPuzzleItem> getAllScalePositionsEnrichedPuzzleItem(long userId) {
        return Mono.defer(() -> {
            AllScalePositionsEnrichedPuzzleItem list = new AllScalePositionsEnrichedPuzzleItem(new ArrayList<>());
            for (BonusGameType game : BonusGameType.values()) {
                list.getItems().add(this.getScalePositionsEnrichedPuzzleItem(game.name(), userId).block());
            }
            return Mono.just(list);
        });
    }

    public Mono<Integer> save(ScalePosition scalePosition) {
        return scalePositionRepository.save(scalePosition);
    }

    public Mono<ScalePosition> findById(Long scalePositionId) {
        return scalePositionRepository.findById(scalePositionId);
    }

    public Mono<ScalePosition> findByGameTypeAndPrice(BonusGameType game, Integer price) {
        return scalePositionRepository.findByGameTypeAndPrice(game.name(), price);
    }

    private ScalePositionWithPuzzleItem fillScalePosition(ScalePosition scalePosition, Map<Integer, PuzzleItem> possibleItems) {
        var puzzleItem = possibleItems.get(scalePosition.getPrice());
        if (Objects.nonNull(puzzleItem)) {
            ScalePositionWithPuzzleItem item = new ScalePositionWithPuzzleItem();
            item.setNominalID(scalePosition.getId());
            item.setPrice(scalePosition.getPrice());
            item.setPuzzleItemId(puzzleItem.getPuzzleItemId());
            item.setUrl(puzzleItem.getUrl());
            possibleItems.remove(scalePosition.getPrice());
            return item;
        }
        return null;
    }
}
