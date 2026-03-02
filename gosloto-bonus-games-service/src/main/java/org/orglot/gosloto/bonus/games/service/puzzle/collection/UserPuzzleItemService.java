package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.Puzzle;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleItemRepository;
import org.orglot.gosloto.bonus.games.service.kafka.PuzzleUpdateSenderService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.cache.UserPuzzleItemCacheService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPuzzleItemService {

  private final UsersPuzzleItemRepository usersPuzzleItemRepository;
  private final UserPuzzleItemCacheService userPuzzleItemCacheService;
  private final PuzzleItemService puzzleItemService;
  private final PuzzleService puzzleService;
  private final UserPuzzleService userPuzzleService;
  private final PuzzleUpdateSenderService puzzleUpdateSenderService;
  private final Random random = new SecureRandom();

  public Mono<Integer> saveUserPuzzleItem(long userId, long puzzleId, long puzzleItemId) {
    return usersPuzzleItemRepository.save(puzzleItemId, puzzleId, userId)
        .elapsed()
        .doOnNext(t -> {
            long ms = t.getT1();
            if (ms > 3000) {
                log.warn("Slow: {}({}, {}, {}) took {} ms", "usersPuzzleItemRepository.save", puzzleItemId, puzzleId, userId, ms);
            }
        })
        .map(Tuple2::getT2)
        .flatMap(result ->
            userPuzzleItemCacheService.addPuzzleItemToCache(userId, puzzleId, puzzleItemId)
                .elapsed()
                .doOnNext(t -> {
                    long ms = t.getT1();
                    if (ms > 3000) {
                        log.warn("Slow: {}({}, {}, {}) took {} ms", "userPuzzleItemCacheService.addPuzzleItemToCache",
                            userId, puzzleId, puzzleItemId, ms);
                    }
                })
                .map(Tuple2::getT2)
                .flatMap(cacheUpdated ->
                    puzzleUpdateSenderService.sendUpdate(userId, List.of(puzzleItemId), "ADDED")
                        .elapsed()
                        .doOnNext(t -> {
                            long ms = t.getT1();
                            if (ms > 3000) {
                                log.warn("Slow: {}({}, {}, {}) took {} ms", "puzzleUpdateSenderService.sendUpdate",
                                    userId, List.of(puzzleItemId), "ADDED", ms);
                            }
                        })
                        .map(Tuple2::getT2)
                        .onErrorResume(e -> {
                          log.error("Failed to send Kafka event for ADDED puzzle item", e);
                          return Mono.empty();
                        })
                        .thenReturn(cacheUpdated)
                )
                .flatMap(cacheUpdated -> {
                  if (cacheUpdated) {
                    return Mono.just(result);
                  } else {
                    return loadAllUserPuzzleItemsFromDbAndCache(userId)
                        .elapsed()
                        .doOnNext(t -> {
                            long ms = t.getT1();
                            if (ms > 3000) {
                                log.warn("Slow: {}({}) took {} ms", "loadAllUserPuzzleItemsFromDbAndCache", userId, ms);
                            }
                        })
                        .map(Tuple2::getT2)
                        .thenReturn(result);
                  }
                })
        )
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when save user puzzle item %s %s %s", userId, puzzleId, puzzleItemId))));
  }

  protected Mono<Integer> deleteUserPuzzleItems(long userId, long puzzleId) {
    return usersPuzzleItemRepository.getUserPuzzleItems(userId, puzzleId)
        .map(UserPuzzleItem::getPuzzleItemId)
        .collectList()
        .flatMap(itemsToDelete ->
            usersPuzzleItemRepository.deleteAllByPuzzleIdAndUserId(puzzleId, userId)
                .flatMap(result ->
                    userPuzzleItemCacheService.deleteUserPuzzleItems(userId)
                        .then(puzzleUpdateSenderService.sendUpdate(userId, itemsToDelete, "REMOVED"))
                        .thenReturn(result)
                )
        )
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
    //тут можно сузить поиск по редкости если не null
    return getUserPuzzleItems(userId)
        .flatMap(userPuzzleItemIds -> {
          var userItemsSet = new HashSet<>(userPuzzleItemIds);
          
          return puzzleItemService.getPuzzleItemsByRarity(rarity)
              .filter(item -> !userItemsSet.contains(item.getId()))
              .collectList()
              .flatMap(notUsedItems -> {
                if (notUsedItems.isEmpty()) {
                  log.debug("No available puzzle items for rarity {} and user {}", rarity, userId);
                  return Mono.empty();
                }
                
                var randomItem = notUsedItems.get(random.nextInt(notUsedItems.size()));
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
   * Оптимизированная версия сборки данных через кеш
   * Собирает PuzzleItemWithSessionCreateDate полностью из кешированных данных
   * Работает как с указанной редкостью, так и без неё (rarityType = null для всех элементов)
   */
  public Mono<List<PuzzleItemWithSessionCreateDate>> findAllEnrichUser(long userId, String rarityType) {
    return Mono.zip(
            // 1. Получаем из кеша элементы пазлов нужной редкости
            puzzleItemService.getCachedPuzzleItemIdsByRarityType(rarityType),
            // 2. Получение пользовательских элементов пазлов
            getUserPuzzleItems(userId),
            // 3. Получение списка всех пазлов
            puzzleService.getAllCachedPuzzles()
        )
    .flatMap(triple -> {
      var cachedRarityItems = triple.getT1();
      var userPuzzleItemIds = triple.getT2();
      var allPuzzles = triple.getT3();

      var userItemsSet = new HashSet<>(userPuzzleItemIds);

      if (cachedRarityItems.isEmpty()) {
        return Mono.just(List.<PuzzleItemWithSessionCreateDate>of());
      }

      var puzzleIds = cachedRarityItems.stream()
          .map(PuzzleItem::getPuzzleId)
          .distinct()
          .toList();

      return userPuzzleService.findUserPuzzlesByPuzzleIds(userId, puzzleIds)
          .defaultIfEmpty(List.of())
          .map(userPuzzles -> {
            var result = assembleEnrichedItems(cachedRarityItems, allPuzzles, userPuzzles, userItemsSet);

            log.debug("Assembled {} enriched items from cache for user {} rarity {}",
                result.size(), userId, rarityType);

            return result;
          });
    })
    .onErrorResume(error -> {
      log.warn("Error in optimized findAllEnrichUser, falling back to empty for user {} rarity {}",
          userId, rarityType, error);
      return Mono.just(List.of());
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
        .collectList()
        .flatMap(allPuzzleItems -> {
          var allPuzzleItemIds = allPuzzleItems.stream()
              .map(UserPuzzleItem::getPuzzleItemId)
              .toList();
          
          return userPuzzleItemCacheService.saveAllUserPuzzleItemIds(allPuzzleItems, userId)
                .then(Mono.just(allPuzzleItemIds))
                .onErrorResume(e -> {
                  log.warn("Failed to cache all puzzle items for user {}, continuing without cache", userId, e);
                  return Mono.just(allPuzzleItemIds);
                });
        })
        .onErrorResume(e -> {
          log.error("Failed to load all user puzzle items from DB for user {}", userId, e);
          return Mono.just(List.of());
        });
  }

  /**
   * Собирает PuzzleItemWithSessionCreateDate из кешированных данных
   */
  private List<PuzzleItemWithSessionCreateDate> assembleEnrichedItems(List<PuzzleItem> itemsToProcess,
                                                                      List<Puzzle> allPuzzles,
                                                                      List<UserPuzzle> userPuzzles,
                                                                      Set<Long> userCollectedItemIds) {
    // Создаем карты для быстрого поиска
    var puzzleMap = allPuzzles.stream()
        .collect(Collectors.toMap(Puzzle::getId, puzzle -> puzzle));
    var userPuzzleMap = userPuzzles.stream()
        .collect(Collectors.toMap(UserPuzzle::getPuzzleId, userPuzzle -> userPuzzle));

    return itemsToProcess.stream()
        .map(puzzleItem -> {
          var puzzle = puzzleMap.get(puzzleItem.getPuzzleId());
          var userPuzzle = userPuzzleMap.get(puzzleItem.getPuzzleId());
          boolean isCollected = userCollectedItemIds.contains(puzzleItem.getId());

          return PuzzleItemWithSessionCreateDate.builder()
              // Данные из PuzzleItem
              .id(puzzleItem.getId())
              .url(puzzleItem.getUrl())
              .position(puzzleItem.getPosition())
              .puzzleId(puzzleItem.getPuzzleId())
              .puzzleRarity(puzzleItem.getRarity())
              .createDate(isCollected ? Instant.now() : null)

              // Данные из Puzzle
              .puzzleUrl(puzzle != null ? puzzle.getUrl() : null)
              .puzzleGameType(puzzle != null && puzzle.getGameType() != null ? puzzle.getGameType().name() : null)
              .puzzleName(puzzle != null ? puzzle.getName() : null)
              .puzzleType(puzzle != null ? puzzle.getType() : null)
              .puzzlePrize(puzzle != null ? puzzle.getPrize() : null)

              // Данные из UserPuzzle
              .userPuzzleCollectedCount(userPuzzle != null ? userPuzzle.getCollectedCount() : 0)
              .userPuzzleCollected(userPuzzle != null ? userPuzzle.getCollected() : false)

              // Дата создания сессии
              .build();
        })
        .toList();
  }
}
