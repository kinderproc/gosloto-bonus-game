package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.puzzle.PuzzleItemRequest;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.orglot.gosloto.starter.cache.local.LocalCacheMapImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@Slf4j
@Service
public class PuzzleItemService {

  private static final Duration DURATION = Duration.ofMinutes(60);
  private static final String ALL_PUZZLE_ITEMS_KEY = "allPuzzleItems";
  private static final String PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN = "puzzleItemsByRarity:%s";

  private final PuzzleItemRepository puzzleItemRepository;
  private final LocalCacheMapImpl<String, List<PuzzleItem>> puzzleItemsCache;
  private final RarityService rarityService;
  private volatile boolean cacheInitialized;
  private final AtomicReference<Mono<List<PuzzleItem>>> puzzleItemsLoading = new AtomicReference<>();
  private final Scheduler scheduler = Schedulers.boundedElastic();

  public PuzzleItemService(PuzzleItemRepository puzzleItemRepository,
                           @Autowired @Qualifier("puzzleItemsCache")
                           KeyValueCache<String, List<PuzzleItem>> puzzleItemsCache,
                           RarityService rarityService) {
    this.puzzleItemRepository = puzzleItemRepository;
    this.puzzleItemsCache = (LocalCacheMapImpl<String, List<PuzzleItem>>) puzzleItemsCache;
    this.rarityService = rarityService;
  }

  @PostConstruct
  public void initCache() {
    loadAllPuzzleItemsFromDbAndCache()
        .doOnSuccess(unused -> {
          cacheInitialized = true;
          log.info("Successfully cached puzzle items with rarity grouping");
        })
        .doOnError(error -> log.error("Failed to initialize puzzle items cache", error))
        .subscribeOn(scheduler).subscribe();
  }

  /**
   * Получает элементы пазлов для конкретного типа редкости из кеша
   * Если rarityType == null, возвращает все элементы пазлов
   */
  public Mono<List<PuzzleItem>> getCachedPuzzleItemIdsByRarityType(String rarityType) {
    if (rarityType == null) {
      // Возвращаем все элементы пазлов из кеша
      return getAllPuzzleItemsFromCache()
          .collectList()
          .defaultIfEmpty(Collections.emptyList());
    }

    return rarityService.findAllByDisplay(true)
        .filter(rarity -> rarityType.equals(rarity.getType()))
        .next()
        .flatMap(rarity -> {
          return getCachedOrLoadByRarity(rarity.getId())
              .flatMapMany(Flux::fromIterable)
              .collectList();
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
        .flatMap(unused -> invalidateCacheForPuzzle(puzzleId))
        .doOnError(error -> log.error("Failed to save puzzle items for puzzleId: {}", puzzleId, error));
  }

  public Mono<Long> create(PuzzleItem puzzleItem) {
    return puzzleItemRepository.create(puzzleItem.getPuzzleId(), puzzleItem.getPosition(), puzzleItem.getUrl())
        .flatMap(id -> invalidateCacheForPuzzle(puzzleItem.getPuzzleId()).then(Mono.just(id)))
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
        .flatMap(count -> invalidateCacheForPuzzle(puzzleId).thenReturn(count))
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
        .flatMap(id -> invalidateCacheForPuzzle(puzzle.getPuzzleId()).thenReturn(id))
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
    return getAllPuzzleItemsFromCache()
        .filter(puzzleItem -> puzzleItem.getPuzzleId() == puzzleId)
        .count()
        .map(Long::intValue);
  }

  public Mono<PuzzleItem> getItemByPuzzleItemId(long puzzleItemId) {
    return getItemByPuzzleItemIdOptimized(puzzleItemId)
        .switchIfEmpty(
            getAllPuzzleItemsFromCache()
                .filter(puzzleItem -> puzzleItem.getId() == puzzleItemId)
                .next()
        );
  }

  /**
   * Оптимизированный поиск элемента по ID через итерацию по кешам редкостей
   */
  private Mono<PuzzleItem> getItemByPuzzleItemIdOptimized(long puzzleItemId) {
    return rarityService.findAllByDisplay(true)
        .map(rarity -> String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity.getId()))
        .flatMap(rarityKey ->
            Mono.justOrEmpty(puzzleItemsCache.get(rarityKey))
                .flatMapMany(Flux::fromIterable)
        )
        .filter(puzzleItem -> puzzleItem.getId() == puzzleItemId)
        .next()
        .doOnNext(found -> log.debug("Found puzzle item {} in rarity cache", puzzleItemId))
        .onErrorResume(error -> {
          log.warn("Error searching in rarity caches for puzzleItemId {}", puzzleItemId, error);
          return Mono.empty();
        });
  }

  /**
   * Получает все элементы пазлов из локального кэша через агрегацию кешей по редкостям
   */
  public Flux<PuzzleItem> getAllPuzzleItemsFromCache() {
    var cachedItems = puzzleItemsCache.get(ALL_PUZZLE_ITEMS_KEY);
    if (Objects.nonNull(cachedItems)) {
      return Flux.fromIterable(cachedItems);
    }

    if (!cacheInitialized) {
      log.debug("Cache not initialized, loading from DB");
      return loadAllPuzzleItemsAndCache();
    }

    return loadAllPuzzleItemsAndCache()
        .onErrorResume(e -> {
          log.warn("Failed to load puzzle items cache", e);
          return Flux.empty();
        });
  }

  /**
   * Загружает и группирует элементы пазлов оптимальным способом для кэширования
   */
  private Flux<PuzzleItem> loadAllPuzzleItemsAndCache() {
    return loadAllPuzzleItemsFromDbAndCache()
        .flatMapMany(Flux::fromIterable)
        .onErrorResume(error -> {
          log.error("Error during puzzle items loading", error);
          return Flux.empty();
        });
  }

  /**
   * Предварительно кеширует элементы по редкостям
   */
  private Mono<Void> preloadRarityCache(List<PuzzleItem> allItems) {
    puzzleItemsCache.put(ALL_PUZZLE_ITEMS_KEY, allItems, DURATION);
    return Flux.fromIterable(allItems)
        .collect(
            Collectors.groupingBy(PuzzleItem::getRarityId)
        )
        .flatMap(groupedItems -> {
          int totalCached = 0;
          for (var entry : groupedItems.entrySet()) {
            var rarityId = entry.getKey();
            var items = entry.getValue();
            var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarityId);

            puzzleItemsCache.put(rarityKey, items, DURATION);
            totalCached += items.size();
          }
          log.info("Preloaded {} rarity caches with {} total items",
              groupedItems.size(), totalCached);
          return Mono.just(true);
        })
        .then();
  }

  private Mono<Void> invalidateCacheForPuzzle(long puzzleId) {
    puzzleItemsCache.remove(ALL_PUZZLE_ITEMS_KEY);
    cacheInitialized = false;
    return rarityService.findAllByDisplay(true)
        .map(rarity -> String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity.getId()))
        .flatMap(key -> {
          puzzleItemsCache.remove(key);
          return Mono.just(key);
        })
        .collectList()
        .doOnNext(r -> log.debug("All rarity caches invalidated for puzzleId: {}", puzzleId))
        .then()
        .doOnError(e -> log.warn("Error invalidating rarity caches for puzzleId: {}, error: {}", puzzleId, e.getMessage()));
  }

  /**
   * Получает элементы пазлов определенной редкости из кеша
   */
  public Flux<PuzzleItem> getPuzzleItemsByRarity(Long rarity) {
    if (rarity == null) {
      return getAllPuzzleItemsFromCache();
    }

    var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity);

    return Mono.justOrEmpty(puzzleItemsCache.get(rarityKey))
        .switchIfEmpty(getCachedOrLoadByRarity(rarity))
        .flatMapMany(Flux::fromIterable)
        .onErrorResume(error -> {
          log.warn("Failed to get items by rarity {} from cache, falling back to filter", rarity, error);
          return getAllPuzzleItemsFromCache()
              .filter(item -> rarity.equals(item.getRarityId()));
        });
  }

  private Flux<PuzzleItem> loadAndCacheByRarity(Long rarity) {
    return getAllPuzzleItemsFromCache()
        .filter(item -> rarity.equals(item.getRarityId()))
        .collectList()
        .flatMap(itemsByRarity -> {
          var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity);
          puzzleItemsCache.put(rarityKey, itemsByRarity, DURATION);
          log.debug("Cached {} items for rarity {}", itemsByRarity.size(), rarity);
          return Mono.just(itemsByRarity);
        })
        .flatMapMany(Flux::fromIterable);
  }

  private Mono<List<PuzzleItem>> getCachedOrLoadByRarity(Long rarity) {
    var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity);
    var cachedItems = puzzleItemsCache.get(rarityKey);
    if (Objects.nonNull(cachedItems)) {
      return Mono.just(cachedItems);
    }
    return loadAndCacheByRarity(rarity).collectList();
  }

  private Mono<List<PuzzleItem>> loadAllPuzzleItemsFromDbAndCache() {
    var loading = puzzleItemsLoading.get();
    if (Objects.nonNull(loading)) {
      return loading;
    }

    var newLoading = puzzleItemRepository.getAllPuzzleItems()
        .collectList()
        .doOnNext(items -> log.info("Loaded {} puzzle items for caching", items.size()))
        .flatMap(items -> preloadRarityCache(items).thenReturn(items))
        .doOnSuccess(unused -> cacheInitialized = true)
        .doFinally(unused -> puzzleItemsLoading.set(null))
        .cache();

    if (puzzleItemsLoading.compareAndSet(null, newLoading)) {
      return newLoading;
    }

    loading = puzzleItemsLoading.get();
    if (Objects.nonNull(loading)) {
      return loading;
    }
    return loadAllPuzzleItemsFromDbAndCache();
  }

}
