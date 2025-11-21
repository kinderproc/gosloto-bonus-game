package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.puzzle.PuzzleItemRequest;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@Slf4j
@Service
public class PuzzleItemService {

  private static final Duration DURATION = Duration.ofMinutes(30);
  private static final String ALL_PUZZLE_ITEMS_KEY_PATTERN = "puzzleItems";
  private static final String PUZZLE_ITEMS_KEY_PATTERN = "puzzleItems:%d";
  private static final String PUZZLE_COUNT_KEY_PATTERN = "puzzleCount:%d";

  private final PuzzleItemRepository puzzleItemRepository;
  private final KeyValueCache<String, List<PuzzleItem>> puzzleItemsCache;
  private final KeyValueCache<String, Integer> puzzleItemsCountCache;
  private volatile boolean cacheInitialized;

  public PuzzleItemService(PuzzleItemRepository puzzleItemRepository,
                           @Autowired @Qualifier("puzzleItemsCache")
                           KeyValueCache<String, List<PuzzleItem>> puzzleItemsCache,
                           @Autowired @Qualifier("puzzleItemsCountCache")
                           KeyValueCache<String, Integer> puzzleItemsCountCache) {
    this.puzzleItemRepository = puzzleItemRepository;
    this.puzzleItemsCache = puzzleItemsCache;
    this.puzzleItemsCountCache = puzzleItemsCountCache;
  }

  @PostConstruct
  public void initCache() {
    loadAndGroupPuzzleItems()
        .doOnNext(this::cacheGroupedItems)
        .doOnComplete(() -> {
            cacheInitialized = true;
            log.info("Successfully cached puzzle items");
        })
        .doOnError(error -> log.error("Failed to initialize puzzle items cache", error))
        .subscribe();
  }

  protected Mono<List<PuzzleItemWithSessionCreateDate>> findAllEnrichUser(long userId, String rarityType) {
    return puzzleItemRepository.findAllEnrichUser(userId, rarityType)
        .collectList()
        .onErrorResume(e -> {
          log.error("Error when findAllEnrichUser {}, error: ", userId, e);
          return Mono.empty();
        });
  }

  /**
   * Сохранение фрагментов пазла
   *
   * @param puzzleId    идентификатор пазла
   * @param puzzleItems фрагменты для пазла
   */
  public Mono<Void> save(long puzzleId, List<PuzzleItemRequest> puzzleItems) {
    return Flux.fromIterable(puzzleItems)
        .flatMap(puzzleItem ->
            puzzleItemRepository.create(puzzleId, puzzleItem.getPuzzleItemId(), puzzleItem.getUrl()))
        .then()
        .doOnSuccess(unused -> invalidateCacheForPuzzle(puzzleId))
        .doOnError(error -> log.error("Failed to save puzzle items for puzzleId: {}", puzzleId, error));
  }

  public Mono<Long> create(PuzzleItem puzzleItem) {
    return puzzleItemRepository.create(puzzleItem.getPuzzleId(), puzzleItem.getPosition(), puzzleItem.getUrl())
        .doOnSuccess(unused -> invalidateCacheForPuzzle(puzzleItem.getPuzzleId()))
        .doOnError(error -> log.error("Failed to create puzzle item: {}", puzzleItem.getPuzzleId(), error));
  }

  /**
   * Получение фрагментов пазлов
   *
   * @param puzzleId идентификатор пазла
   * @return фрагменты пазла
   */
  public Flux<PuzzleItem> getItems(long puzzleId) {
    return puzzleItemRepository.getItems(puzzleId);
  }

  /**
   * Обновление фрагмента пазла
   *
   * @param puzzleId    идентификатор пазла
   * @param puzzleItems список фрагментов
   * @return количество обновленных записей
   */
  public Mono<Long> update(long puzzleId, List<PuzzleItemRequest> puzzleItems) {
    return Flux.fromIterable(puzzleItems)
        .flatMap(puzzleItem ->
            puzzleItemRepository.update(puzzleId, puzzleItem.getPuzzleItemId(), puzzleItem.getUrl())
        )
        .count()
        .doOnSuccess(unused -> invalidateCacheForPuzzle(puzzleId))
        .doOnError(error -> log.error("Failed to update puzzle items for puzzleId: {}", puzzleId, error));
  }

  /**
   * Updates a puzzle item by its id.
   *
   * @param puzzle the puzzle item to be updated
   * @return a Mono of Long
   */
  public Mono<Long> updateById(PuzzleItem puzzle) {
    return puzzleItemRepository.updateById(puzzle)
        .doOnSuccess(unused -> invalidateCacheForPuzzle(puzzle.getPuzzleId()))
        .doOnError(error -> log.error("Failed to update puzzle item by id: {}", puzzle.getId(), error));
  }

  /**
   * Retrieves a puzzle item by its id.
   *
   * @param id the id of the puzzle item
   * @return a Mono of PuzzleItem
   */
  public Mono<PuzzleItem> getById(long id) {
    return puzzleItemRepository.getById(id);
  }

  public Mono<Integer> getCountByPuzzleId(long puzzleId) {
    var countKey = String.format(PUZZLE_COUNT_KEY_PATTERN, puzzleId);

    return Mono.fromCallable(() -> puzzleItemsCountCache.get(countKey))
        .switchIfEmpty(loadAndCacheCount(puzzleId));
  }

  public Mono<PuzzleItem> getItemByPuzzleItemId(long puzzleItemId) {
    return Mono.fromCallable(() -> puzzleItemsCache.get(ALL_PUZZLE_ITEMS_KEY_PATTERN))
        .flatMapMany(items -> Objects.nonNull(items) ? Flux.fromIterable(items) : Flux.empty())
        .switchIfEmpty(loadAllPuzzleItemsAndCache())
        .filter(puzzleItem -> puzzleItem.getId() == puzzleItemId)
        .next();
  }

  /**
   * Получает все элементы пазлов из локального кэша
   */
  public Flux<PuzzleItem> getAllPuzzleItemsFromCache() {
    if (!cacheInitialized) {
      log.debug("Cache not initialized, loading from DB");
      return loadAllPuzzleItemsAndCache();
    }

    return Mono.defer(() -> {
          var cachedPuzzleItems = puzzleItemsCache.get(ALL_PUZZLE_ITEMS_KEY_PATTERN);
          if (cachedPuzzleItems == null) {
            return Mono.empty();
          }
          return Mono.just(new ArrayList<>(puzzleItemsCache.get(ALL_PUZZLE_ITEMS_KEY_PATTERN)));
        })
        .flatMapMany(Flux::fromIterable)
        .switchIfEmpty(loadAllPuzzleItemsAndCache())
        .onErrorResume(e -> {
          log.warn("Failed to get items from cache, falling back to DB", e);
          return puzzleItemRepository.getAllPuzzleItems();
        });
  }

  private Mono<Integer> loadAndCacheCount(long puzzleId) {
    return puzzleItemRepository.getItems(puzzleId)
        .count()
        .map(Long::intValue)
        .doOnNext(count -> {
          var countKey = String.format(PUZZLE_COUNT_KEY_PATTERN, puzzleId);
          puzzleItemsCountCache.put(countKey, count, DURATION);
        });
  }

  private Mono<List<PuzzleItem>> loadAndCacheItems(long puzzleId) {
    return puzzleItemRepository.getItems(puzzleId)
        .collectList()
        .doOnNext(items -> {
          var itemsKey = String.format(PUZZLE_ITEMS_KEY_PATTERN, puzzleId);
          puzzleItemsCache.put(itemsKey, items, DURATION);
          log.debug("Cached {} items for puzzleId: {}", items.size(), puzzleId);
        });
  }

  /**
   * Загружает и группирует элементы пазлов оптимальным способом для кэширования
   */
  private Flux<PuzzleItem> loadAllPuzzleItemsAndCache() {
    return puzzleItemRepository.getAllPuzzleItems()
        .collectList()
        .flatMap(items -> {
          log.info("Loaded {} puzzle items for caching", items.size());
          puzzleItemsCache.put(ALL_PUZZLE_ITEMS_KEY_PATTERN, items, DURATION);
          return Mono.just(items);
        })
        .flatMapMany(Flux::fromIterable)
        .onErrorResume(error -> {
          log.error("Error during puzzle items loading", error);
          return Flux.empty();
        });
  }

  /**
   * Загружает и группирует элементы пазлов оптимальным способом для кэширования
   */
  private Flux<Map<Long, List<PuzzleItem>>> loadAndGroupPuzzleItems() {
    return puzzleItemRepository.getAllPuzzleItems()
        .collectList()
        .map(items -> {
          log.info("Loaded {} puzzle items for caching", items.size());
          puzzleItemsCache.put(ALL_PUZZLE_ITEMS_KEY_PATTERN, items, DURATION);
          return items.stream()
              .collect(Collectors.groupingBy(PuzzleItem::getPuzzleId));
        })
        .flux()
        .onErrorResume(error -> {
          log.error("Error during puzzle items loading", error);
          return Flux.empty();
        });
  }

  /**
   * Кэширует сгруппированные элементы пазлов
   */
  private void cacheGroupedItems(Map<Long, List<PuzzleItem>> groupedItems) {
    try {
      int totalCached = 0;
      for (Map.Entry<Long, List<PuzzleItem>> entry : groupedItems.entrySet()) {
        var puzzleId = entry.getKey();
        var items = new ArrayList<>(entry.getValue());

        var itemsKey = String.format(PUZZLE_ITEMS_KEY_PATTERN, puzzleId);
        var countKey = String.format(PUZZLE_COUNT_KEY_PATTERN, puzzleId);

        puzzleItemsCache.put(itemsKey, items, DURATION);
        puzzleItemsCountCache.put(countKey, items.size(), DURATION);

        totalCached += items.size();
      }
      log.info("Successfully cached {} puzzle items across {} puzzles", totalCached, groupedItems.size());
    } catch (Exception e) {
      log.error("Error caching grouped items: {}", e.getMessage(), e);
    }
  }

  private void invalidateCacheForPuzzle(long puzzleId) {
    try {
      var itemsKey = String.format(PUZZLE_ITEMS_KEY_PATTERN, puzzleId);
      var countKey = String.format(PUZZLE_COUNT_KEY_PATTERN, puzzleId);

      puzzleItemsCache.remove(itemsKey);
      puzzleItemsCountCache.remove(countKey);
      puzzleItemsCache.remove(ALL_PUZZLE_ITEMS_KEY_PATTERN);

      log.debug("Cache invalidated for puzzleId: {}", puzzleId);
    } catch (Exception e) {
      log.warn("Error invalidating cache for puzzleId: {}, error: {}", puzzleId, e.getMessage());
    }
  }

}
