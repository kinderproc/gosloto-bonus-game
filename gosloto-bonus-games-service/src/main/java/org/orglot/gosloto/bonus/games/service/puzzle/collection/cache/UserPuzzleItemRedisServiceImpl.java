package org.orglot.gosloto.bonus.games.service.puzzle.collection.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
public class UserPuzzleItemRedisServiceImpl implements UserPuzzleItemCacheService {

  private static final String USER_PUZZLE_ITEMS_KEY_PATTERN = "user:puzzle:items:%d:%d";
  private static final String ALL_USER_PUZZLE_ITEMS_KEY_PATTERN = "user:puzzle:items:%d:*";

  private static final Duration TTL = Duration.ofMinutes(30);

  private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

  public UserPuzzleItemRedisServiceImpl(
      @Autowired @Qualifier("puzzleRedisTemplate")
      ReactiveRedisTemplate<String, String> reactiveRedisTemplate
  ) {
    this.reactiveRedisTemplate = reactiveRedisTemplate;
  }

  @Override
  public Mono<Void> saveUserPuzzleItemIds(List<Long> puzzleItemIds, long userId, long puzzleId) {
    String key = String.format(USER_PUZZLE_ITEMS_KEY_PATTERN, userId, puzzleId);
    
    if (puzzleItemIds.isEmpty()) {
      return Mono.empty();
    }

    String[] values = puzzleItemIds.stream()
        .map(String::valueOf)
        .toArray(String[]::new);

    return reactiveRedisTemplate.opsForSet().add(key, values)
        .then(reactiveRedisTemplate.expire(key, TTL))
        .then()
        .doOnError(e -> log.error("Error saving user puzzle items to Redis: userId={}, puzzleId={}, count={}",
            userId, puzzleId, puzzleItemIds.size(), e))
        .onErrorResume(e -> Mono.empty());
  }

  @Override
  public Flux<Long> getUserPuzzleItemIds(long userId) {
    String keyPattern = String.format(ALL_USER_PUZZLE_ITEMS_KEY_PATTERN, userId);

    return reactiveRedisTemplate.keys(keyPattern)
        .flatMap(key -> reactiveRedisTemplate.opsForSet().members(key))
        .map(Long::valueOf)
        .doOnError(e -> log.error("Error getting all user puzzle items from Redis: userId={}", userId, e))
        .onErrorResume(e -> Flux.empty());
  }

  @Override
  public Mono<Void> deleteUserPuzzleItems(long userId, long puzzleId) {
    String key = String.format(USER_PUZZLE_ITEMS_KEY_PATTERN, userId, puzzleId);

    return reactiveRedisTemplate.delete(key)
        .doOnNext(deleted -> log.debug("Deleted {} user puzzle items from Redis: userId={}, puzzleId={}", deleted, userId, puzzleId))
        .doOnError(e -> log.error("Error deleting user puzzle items from Redis: userId={}, puzzleId={}", userId, puzzleId, e))
        .then()
        .onErrorResume(e -> Mono.empty());
  }

  @Override
  public Mono<Integer> getUserPuzzleItemsCount(long userId, long puzzleId) {
    String key = String.format(USER_PUZZLE_ITEMS_KEY_PATTERN, userId, puzzleId);

    return reactiveRedisTemplate.opsForSet().size(key)
        .map(Long::intValue)
        .timeout(Duration.ofSeconds(2))
        .doOnError(e -> log.error("Error getting puzzle items count: userId={}, puzzleId={}, error: {}", 
            userId, puzzleId, e.getMessage(), e))
        .onErrorResume(e -> {
          log.warn("Cache operation failed, returning empty for count query: userId={}, puzzleId={}", userId, puzzleId);
          return Mono.empty();
        });
  }

}
