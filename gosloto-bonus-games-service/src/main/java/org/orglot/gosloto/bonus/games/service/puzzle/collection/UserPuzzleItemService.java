package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleItemRepository;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.cache.UserPuzzleItemCacheService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.util.List;
import java.util.Objects;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPuzzleItemService {

  private final UsersPuzzleItemRepository usersPuzzleItemRepository;
  private final UserPuzzleItemCacheService userPuzzleItemCacheService;
  private final PuzzleItemService puzzleItemService;
  private final Random random = new SecureRandom();

  public Mono<Integer> saveUserPuzzleItem(long userId, long puzzleId, long puzzleItemId) {
    return usersPuzzleItemRepository.save(puzzleItemId, puzzleId, userId)
        .flatMap(result -> userPuzzleItemCacheService.deleteUserPuzzleItems(userId, puzzleId).then(Mono.just(result)))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save user puzzle item %s %s %s", userId, puzzleId, puzzleItemId))));
  }

  protected Mono<Integer> deleteUserPuzzleItems(long userId, long puzzleId) {
    return usersPuzzleItemRepository.deleteAllByPuzzleIdAndUserId(puzzleId, userId)
        .flatMap(result -> userPuzzleItemCacheService.deleteUserPuzzleItems(userId, puzzleId).then(Mono.just(result)))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when deleteUserPuzzleItems %s, %s", puzzleId, userId))));
  }

  protected Mono<Boolean> isCollectedUserPuzzle(long userId, long puzzleId) {
    return Mono.zip(
        getUserPuzzleItemsCount(userId, puzzleId),
        puzzleItemService.getCountByPuzzleId(puzzleId))
        .map(tuple -> tuple.getT1().equals(tuple.getT2()))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when check collected user puzzle %s %s", userId, puzzleId))))
        .switchIfEmpty(
            Mono.error(new RuntimeException(String.format("Error when check collected user puzzle (empty) %s %s", userId, puzzleId))));
  }

  private Mono<Integer> getUserPuzzleItemsCount(long userId, long puzzleId) {
    return userPuzzleItemCacheService.getUserPuzzleItemsCount(userId, puzzleId)
        .switchIfEmpty(loadFromDbAndCache(userId, puzzleId))
        .onErrorResume(e -> {
          log.warn("Cache operation failed for user {} puzzle {}, falling back to DB", userId, puzzleId, e);
          return loadFromDbAndCache(userId, puzzleId);
        })
        .switchIfEmpty(Mono.just(0));
  }

  private Mono<Integer> loadFromDbAndCache(long userId, long puzzleId) {
    return usersPuzzleItemRepository.getUserPuzzleItems(userId, puzzleId)
        .map(UserPuzzleItem::getPuzzleItemId)
        .collectList()
        .flatMap(puzzleItemIds -> 
            userPuzzleItemCacheService.saveUserPuzzleItemIds(puzzleItemIds, userId, puzzleId)
                .doOnError(e -> log.warn("Failed to cache puzzle items for user {} puzzle {}, continuing without cache", 
                    userId, puzzleId, e))
                .onErrorResume(e -> Mono.empty())
                .then(Mono.just(puzzleItemIds.size()))
        )
        .onErrorResume(e -> {
          log.error("Failed to load puzzle items from DB for user {} puzzle {}", userId, puzzleId, e);
          return Mono.just(0);
        });
  }

  /**
   * Получение случайного элемента пазла конкретного пользователя указанной редкости ранее еще не полученного,
   * используя локальный кэш для элементов пазлов и Redis для пользовательских данных.
   *
   * @param userId   идентификатор пользователя
   * @param rarity   редкость пазла (строка)
   * @return элемент пазла или empty
   */
  public Mono<PuzzleItem> getRandomNotUsed(long userId, Long rarity) {
    return puzzleItemService.getAllPuzzleItemsFromCache()
        .filter(item -> Objects.isNull(rarity) || rarity.equals(item.getRarityId()))
        .collectList()
        .flatMap(availableItems -> {
          if (availableItems.isEmpty()) {
            log.debug("No puzzle items found for rarity: {}", rarity);
            return Mono.empty();
          }
          
          return getUserPuzzleItems(userId)
              .flatMap(userPuzzleItemIds -> {
                List<PuzzleItem> notUsedItems = availableItems.stream()
                    .filter(item -> !userPuzzleItemIds.contains(item.getId()))
                    .toList();
                
                if (notUsedItems.isEmpty()) {
                  log.debug("All puzzle items of rarity {} already used by user {}", rarity, userId);
                  return Mono.empty();
                }
                
                PuzzleItem randomItem = notUsedItems.get(random.nextInt(notUsedItems.size()));
                log.debug("Selected random puzzle item {} for user {} with rarity {}", 
                    randomItem.getId(), userId, rarity);
                
                return Mono.just(randomItem);
              });
        })
        .onErrorResume(e -> {
          log.error("Error when get random not used puzzle item for user {}, rarity {}, error: ", 
              userId, rarity, e);
          return Mono.empty();
        });
  }

  /**
   * Получает список ID пазлов пользователя с fallback загрузкой из БД
   */
  private Mono<List<Long>> getUserPuzzleItems(long userId) {
    return userPuzzleItemCacheService.getUserPuzzleItemIds(userId)
        .collectList()
        .flatMap(cachedItems -> {
          if (cachedItems.isEmpty()) {
            log.debug("No cached puzzle items found for user {}, loading from DB", userId);
            return loadAllUserPuzzleItemsFromDbAndCache(userId);
          }
          return Mono.just(cachedItems);
        })
        .onErrorResume(e -> {
          log.warn("Error getting user puzzle items from cache for user {}, falling back to DB", userId, e);
          return loadAllUserPuzzleItemsFromDbAndCache(userId);
        });
  }

  /**
   * Загружает все пользовательские элементы пазлов из БД и кэширует их по puzzleId
   */
  private Mono<List<Long>> loadAllUserPuzzleItemsFromDbAndCache(long userId) {
    return usersPuzzleItemRepository.getAllUserPuzzleItems(userId)
        .groupBy(UserPuzzleItem::getPuzzleId)
        .flatMap(group -> 
            group.map(UserPuzzleItem::getPuzzleItemId)
                .collectList()
                .flatMap(puzzleItemIds -> 
                    userPuzzleItemCacheService.saveUserPuzzleItemIds(puzzleItemIds, userId, group.key())
                        .then(Mono.just(puzzleItemIds))
                        .onErrorResume(e -> {
                          log.warn("Failed to cache puzzle items for user {} puzzle {}, continuing without cache", 
                              userId, group.key(), e);
                          return Mono.just(puzzleItemIds);
                        })
                )
        )
        .collectList()
        .map(lists -> lists.stream().flatMap(List::stream).toList())
        .onErrorResume(e -> {
          log.error("Failed to load all user puzzle items from DB for user {}", userId, e);
          return Mono.just(List.of());
        });
  }
}
