package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.exception.NotEnoughPuzzleItemsForGameException;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.util.stream.Collectors.counting;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScalePositionService {

    private final ScalePositionRepository scalePositionRepository;
    private final UserSessionService userSessionService;
    private final UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    private final PuzzleItemService puzzleItemService;

    /**
     *
     * Подбор пазла для всех имеющихся позиций шкалы
     * @param gameType тип игры
     * @param userId идентификатор пользователя
     * @return список позиций шкалы с подобранным элементом пазла для конкретной игры
     */
    public ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(String gameType, Long userId) {
        Game game = Game.valueOf(gameType);
        var scalePositions = scalePositionRepository.findByGameType(game);
        var usersPuzzleItemIds = userSessionService.findByUserIdAndGameType(userId, game)
                .stream()
                .map(UserSession::getPuzzleItemId).collect(Collectors.toList());

        var usersPuzzleItems = puzzleItemService.findByIds(usersPuzzleItemIds);

        List<ScalePositionWithPuzzleItem> scalePositionWithPuzzleItemList = new ArrayList<>();

        scalePositions.forEach(scalePosition -> {
            userPuzzleItemRedisRepository.clearFullyCompletedPuzzles(userId, game, scalePosition.getId());

            var puzzleForScalePosition = pickUpPuzzleItemForScalePosition(scalePosition, userId, game, usersPuzzleItems);

            scalePositionWithPuzzleItemList.add(ScalePositionWithPuzzleItem.builder()
                    .price(scalePosition.getPrice())
                    .puzzleItemId(puzzleForScalePosition.getPuzzleItemId())
                    .url(puzzleForScalePosition.getUrl())
                    .build());
            userPuzzleItemRedisRepository.save(userId, game, puzzleForScalePosition).block();
        });

        return ScalePositionsEnrichedPuzzleItem.builder()
                .gameType(game.name())
                .scalePositionWithPuzzleItemList(scalePositionWithPuzzleItemList)
                .build();
    }

    /**
     * Подбор пазла для конкретной позиции шкалы определенной игры, учитывая покупки и просмотры пазлов пользователя
     *
     * @param scalePosition - позиция шкалы
     * @param userId - идентификатор пользователя
     * @param gameType - тип игры
     * @param usersPuzzleItems пазлы, приобретенные пользователем
     * @return подобранный пазл для конкретной позиции шкалы
     * @exception NotEnoughPuzzleItemsForGameException - в случае если не удалось подобрать пазл по условиям
     */
    private PuzzleItem pickUpPuzzleItemForScalePosition(ScalePosition scalePosition, long userId,
                                                        Game gameType, List<PuzzleItem> usersPuzzleItems) {
        var puzzleItemIdsFromTempStorage = userPuzzleItemRedisRepository
                .multiGet(userId, gameType, scalePosition.getId())
                .map(PuzzleItem::getPuzzleItemId).collectList().block();

        var puzzleItemFromDB = usersPuzzleItems.stream()
                .filter(puzzle -> puzzle.getScalePositionId() == scalePosition.getId())
                .collect(Collectors.toList());

        var puzzleItemIdsFromDB = puzzleItemFromDB.stream()
                .map(PuzzleItem::getPuzzleItemId)
                .collect(Collectors.toList());

        var idsForExclude = Stream.of(puzzleItemIdsFromTempStorage, puzzleItemIdsFromDB)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .distinct()
                .collect(Collectors.toList());

        var notUsedPuzzleItems = puzzleItemService.findByScalePositionIdAndExcludePuzzleItemIds(scalePosition.getId(),
                idsForExclude);

        var puzzleIdToPuzzleItemCount = notUsedPuzzleItems
                .stream()
                .collect(Collectors.groupingBy(PuzzleItem::getPuzzleId, counting()));

        var puzzleIdOfLeastPuzzleItemCount = puzzleIdToPuzzleItemCount
                .entrySet()
                .stream()
                .min(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .orElseThrow(NotEnoughPuzzleItemsForGameException::new)
                .getKey();

        return notUsedPuzzleItems.stream()
                .filter(puzzleItem -> puzzleItem.getPuzzleId() == puzzleIdOfLeastPuzzleItemCount)
                .findAny()
                .orElseThrow(NotEnoughPuzzleItemsForGameException::new);
    }

    public Integer getPrice(String puzzleItemId) {
        PuzzleItem puzzleItem = puzzleItemService.findById(puzzleItemId);
        ScalePosition scalePosition = scalePositionRepository.findById(puzzleItem.getScalePositionId());
        return scalePosition.getPrice();
    }
}
