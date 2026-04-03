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
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@Slf4j
@Service
public class PuzzleItemService {

  private static final Duration DURATION = Duration.ofMinutes(60);
  private static final String PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN = "puzzleItemsByRarity:%s";

  private final PuzzleItemRepository puzzleItemRepository;
  private final LocalCacheMapImpl<String, List<PuzzleItem>> puzzleItemsCache;
  private final RarityService rarityService;
  private volatile boolean cacheInitialized;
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
    loadPuzzleItemsWithRarityPreload()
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
          var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity.getId());
          return Mono.justOrEmpty(puzzleItemsCache.get(rarityKey))
              .switchIfEmpty(loadAndCacheByRarity(rarity.getId()).collectList()
                  .switchIfEmpty(Mono.just(Collections.emptyList()))
              );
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
        .doOnSuccess(id -> invalidateCacheForPuzzle(puzzleId).then(Mono.just(id)))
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
        .doOnSuccess(id -> invalidateCacheForPuzzle(puzzle.getPuzzleId()).then(Mono.just(id)))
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
    if (!cacheInitialized) {
      log.debug("Cache not initialized, loading from DB");
      return loadAllPuzzleItemsAndCache();
    }

    return getAllPuzzleItemsFromRarityCaches()
        .switchIfEmpty(loadAllPuzzleItemsAndCache())
        .onErrorResume(e -> {
          log.warn("Failed to get items from rarity caches, falling back to DB", e);
          return puzzleItemRepository.getAllPuzzleItems();
        });
  }

  /**
   * Получает все элементы через агрегацию кешей редкостей
   */
  private Flux<PuzzleItem> getAllPuzzleItemsFromRarityCaches() {
    return rarityService.findAllByDisplay(true)
      .flatMap(rarity -> {
        var rarityKey = String.format(PUZZLE_ITEMS_BY_RARITY_KEY_PATTERN, rarity.getId());
        return Mono.justOrEmpty(puzzleItemsCache.get(rarityKey))
                .flatMapMany(Flux::fromIterable)
                .switchIfEmpty(loadAndCacheByRarity(rarity.getId()));
          })
        .doOnComplete(() -> log.debug("Aggregated all puzzle items from rarity caches"));
  }

  /**
   * Загружает и группирует элементы пазлов оптимальным способом для кэширования
   */
  private Flux<PuzzleItem> loadAllPuzzleItemsAndCache() {
    return getFromDBAndCache()
        .flatMapMany(Flux::fromIterable)
        .onErrorResume(error -> {
          log.error("Error during puzzle items loading", error);
          return Flux.empty();
        });
  }

  /**
   * Загружает элементы пазлов и предварительно группирует их по редкостям
   */
  private Mono<Void> loadPuzzleItemsWithRarityPreload() {
    return getFromDBAndCache()
        .flatMap(this::preloadRarityCache)
        .onErrorResume(error -> {
          log.error("Error during puzzle items loading", error);
          return Mono.empty();
        });
  }

  /**
   * Предварительно кеширует элементы по редкостям
   */
  private Mono<Void> preloadRarityCache(List<PuzzleItem> allItems) {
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
        .flatMapMany(items -> Objects.nonNull(items) ? Flux.fromIterable(items) : loadAndCacheByRarity(rarity))
        .switchIfEmpty(loadAndCacheByRarity(rarity))
        .onErrorResume(error -> {
          log.warn("Failed to get items by rarity {} from cache, falling back to filter", rarity, error);
          return getAllPuzzleItemsFromCache()
              .filter(item -> rarity.equals(item.getRarityId()));
        });
  }

  private Flux<PuzzleItem> loadAndCacheByRarity(Long rarity) {
    return puzzleItemRepository.getAllPuzzleItems()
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

  private Mono<List<PuzzleItem>> getFromDBAndCache() {
    return puzzleItemRepository.getAllPuzzleItems()
        .collectList()
        .doOnNext(items -> log.info("Loaded {} puzzle items for caching", items.size()));
  }

}
