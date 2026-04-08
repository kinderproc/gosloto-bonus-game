package org.orglot.gosloto.bonus.games.service.puzzle.collection;

import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.Puzzle;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import javax.annotation.PostConstruct;

@Slf4j
@Service
public class PuzzleService {

  private static final Duration CACHE_DURATION = Duration.ofMinutes(60);
  private static final String ALL_PUZZLES_KEY = "allPuzzles";

  private final PuzzleRepository puzzleRepository;
  private final KeyValueCache<String, List<Puzzle>> puzzleCache;
  private volatile boolean cacheInitialized;
  private final Scheduler scheduler = Schedulers.boundedElastic();

  public PuzzleService(PuzzleRepository puzzleRepository,
                       @Autowired @Qualifier("puzzleCache")
                       KeyValueCache<String, List<Puzzle>> puzzleCache) {
    this.puzzleRepository = puzzleRepository;
    this.puzzleCache = puzzleCache;
  }

  @PostConstruct
  public void initCache() {
    getFromDBAndCache()
        .doOnSuccess(unused -> {
          cacheInitialized = true;
          log.info("Successfully cached all puzzles");
        })
        .doOnError(error -> log.error("Failed to initialize puzzles cache", error))
        .subscribeOn(scheduler)
        .subscribe();
  }

  /**
   * Gets all cached puzzles
   */
  public Mono<List<Puzzle>> getAllCachedPuzzles() {
    if (!cacheInitialized) {
      return findAllPuzzles().collectList().defaultIfEmpty(List.of());
    }

    return Mono.justOrEmpty(puzzleCache.get(ALL_PUZZLES_KEY))
        .flatMapMany(Flux::fromIterable)
        .switchIfEmpty(getFromDBAndCache().flatMapMany(Flux::fromIterable))
        .collectList();
  }

  protected Mono<Integer> findPuzzleById(long puzzleId) {
    return puzzleRepository.findById(puzzleId)
        .switchIfEmpty(Mono.error(new RuntimeException(String.format("Error when find puzzle (empty) %s", puzzleId))))
        .onErrorResume(e ->
            Mono.error(new RuntimeException(String.format("Error when find puzzle %s", puzzleId))));
  }

  /**
   * Поиск пазлов
   *
   * @return список пазлов
   */
  public Flux<Puzzle> search(int offset, int limit, String searchString, String rarity) {
    return puzzleRepository.getPuzzles(offset, limit, searchString, rarity);
  }

  /**
   * Получение пазла
   *
   * @param puzzleId идентификатор пазла
   * @return пазл
   */
  public Mono<Puzzle> getPuzzle(long puzzleId) {
    return puzzleRepository.getPuzzle(puzzleId);
  }

  /**
   * Сохранение пазла
   *
   * @param puzzleRequest Данные пазла
   * @return результат сохранения
   */
  public Mono<Long> save(PuzzleRequest puzzleRequest) {
    return puzzleRepository.save(puzzleRequest.getName(), puzzleRequest.getUrl(), puzzleRequest.getGameType(),
            puzzleRequest.getRarity(), puzzleRequest.getType(), puzzleRequest.getPrize())
        .doOnSuccess(unused -> invalidateCache())
        .doOnError(error -> log.error("Failed to save puzzle: {}", puzzleRequest.getName(), error));
  }

  /**
   * Updates a puzzle.
   *
   * @param puzzleId      the id of the puzzle
   * @param puzzleRequest the puzzle request
   * @return a Mono of Integer
   */
  public Mono<Integer> update(long puzzleId, PuzzleRequest puzzleRequest) {
    return puzzleRepository.update(puzzleId, puzzleRequest.getName(), puzzleRequest.getUrl(),
            puzzleRequest.getGameType(), puzzleRequest.getRarity(), puzzleRequest.getType(),
            puzzleRequest.getPrize())
        .doOnSuccess(unused -> invalidateCache())
        .doOnError(error -> log.error("Failed to update puzzle with id: {}", puzzleId, error));
  }

  /**
   * Updates a puzzle by its id.
   *
   * @param puzzle the puzzle to be updated
   * @return a Mono of Long
   */
  public Mono<Long> updatePuzzleById(Puzzle puzzle) {
    return puzzleRepository.updatePuzzleById(puzzle)
        .doOnSuccess(unused -> invalidateCache())
        .doOnError(error -> log.error("Failed to update puzzle by id: {}", puzzle.getId(), error));
  }

  /**
   * Поиск всех пазлов
   *
   * @return список найденных пазлов
   */
  private Flux<Puzzle> findAllPuzzles() {
    return puzzleRepository.findPuzzles();
  }

  private Mono<List<Puzzle>> getFromDBAndCache() {
    return findAllPuzzles()
        .collectList()
        .flatMap(puzzles -> {
          puzzleCache.put(ALL_PUZZLES_KEY, puzzles, CACHE_DURATION);
          log.info("Cached {} puzzles", puzzles.size());
          return Mono.just(puzzles);
        });
  }

  /**
   * Invalidates the puzzle cache
   */
  private void invalidateCache() {
    try {
      puzzleCache.remove(ALL_PUZZLES_KEY);
      log.debug("Puzzle cache invalidated");
    } catch (Exception e) {
      log.warn("Error invalidating puzzle cache: {}", e.getMessage());
    }
  }

}
