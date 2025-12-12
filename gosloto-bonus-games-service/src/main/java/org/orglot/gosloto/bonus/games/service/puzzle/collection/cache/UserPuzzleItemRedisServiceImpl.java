package org.orglot.gosloto.bonus.games.service.puzzle.collection.cache;

import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserPuzzleItemRedisServiceImpl implements UserPuzzleItemCacheService {

  private static final String ALL_USER_PUZZLE_ITEMS_KEY = "user:puzzle:items:%d";

  private static final Duration TTL = Duration.ofMinutes(60);

  private final ReactiveRedisTemplate<String, String> reactiveRedisTemplate;

  public UserPuzzleItemRedisServiceImpl(
      @Autowired @Qualifier("puzzleRedisTemplate")
      ReactiveRedisTemplate<String, String> reactiveRedisTemplate
  ) {
    this.reactiveRedisTemplate = reactiveRedisTemplate;
  }

  @Override
  public Mono<Void> saveUserPuzzleItemIds(List<Long> puzzleItemIds, long userId, long puzzleId) {
    var key = String.format(ALL_USER_PUZZLE_ITEMS_KEY, userId);

    if (puzzleItemIds.isEmpty()) {
      return Mono.empty();
    }

    String value = puzzleItemIds.stream()
        .map(String::valueOf)
        .collect(Collectors.joining(","));

    return reactiveRedisTemplate.opsForHash()
        .put(key, String.valueOf(puzzleId), value)
        .then(reactiveRedisTemplate.expire(key, TTL))
        .then()
        .doOnError(e -> log.error("Error saving user puzzle items to Redis: userId={}, puzzleId={}, count={}",
            userId, puzzleId, puzzleItemIds.size(), e))
        .onErrorResume(e -> Mono.empty());
  }

  @Override
  public Flux<Long> getUserPuzzleItemIds(long userId) {
    var key = String.format(ALL_USER_PUZZLE_ITEMS_KEY, userId);

    return reactiveRedisTemplate.opsForHash().entries(key)
        .flatMap(entry -> {
          if (entry.getValue() == null || entry.getKey() == null) {
            return Flux.empty();
          }

          List<Long> itemIds = new ArrayList<>();
          for (String id : entry.getValue().toString().split(",")) {
            if (!id.trim().isEmpty()) {
              itemIds.add(Long.valueOf(id.trim()));
            }
          }
          return Flux.fromIterable(itemIds);
        })
        .doOnError(e -> log.error("Error getting all user puzzle items from Redis: userId={}", userId, e))
        .onErrorResume(e -> Flux.empty());
  }

  @Override
  public Mono<Void> deleteUserPuzzleItems(long userId) {
    var key = String.format(ALL_USER_PUZZLE_ITEMS_KEY, userId);

    return reactiveRedisTemplate.opsForHash().delete(key)
        .doOnNext(deleted -> log.debug("Deleted {} user puzzle items from Redis: userId={}", deleted, userId))
        .doOnError(e -> log.error("Error deleting user puzzle items from Redis: userId={}, {}", userId, e.getMessage()))
        .then()
        .onErrorResume(e -> Mono.empty());
  }

  @Override
  public Mono<Integer> getUserPuzzleItemsCount(long userId, long puzzleId) {
    var key = String.format(ALL_USER_PUZZLE_ITEMS_KEY, userId);
    return reactiveRedisTemplate.hasKey(key)
        .flatMap(exists -> {
          if (!exists) {
            return Mono.empty();
          }
          return reactiveRedisTemplate.opsForHash().entries(key)
              .filter(entry -> entry.getKey().equals(String.valueOf(puzzleId)))
              .next()
              .map(value -> {
                if (value.getValue() == null || value.getKey() == null) {
                  return 0;
                }
                return value.getValue().toString().split(",").length;
              })
              .defaultIfEmpty(0)
              .timeout(Duration.ofSeconds(2))
              .doOnError(e -> log.error("Error getting puzzle items count: userId={}, puzzleId={}, error: {}",
                  userId, puzzleId, e.getMessage(), e))
              .onErrorResume(e -> {
                log.warn("Cache operation failed, returning empty for count query: userId={}, puzzleId={}", userId, puzzleId);
                return Mono.empty();
              });
        });
  }

  @Override
  public Mono<Void> saveAllUserPuzzleItemIds(List<UserPuzzleItem> allPuzzleItems, long userId) {
    if (allPuzzleItems.isEmpty()) {
      return Mono.just(userId).then();
    }

    var puzzleItemsByPuzzleId = allPuzzleItems.stream()
        .collect(Collectors.groupingBy(
            UserPuzzleItem::getPuzzleId,
            Collectors.mapping(
                UserPuzzleItem::getPuzzleItemId,
                Collectors.toList()
            )
        ));

    return Flux.fromIterable(puzzleItemsByPuzzleId.entrySet())
        .concatMap(entry -> saveUserPuzzleItemIds(entry.getValue(), userId, entry.getKey()), 50)
        .then()
        .doOnError(e -> log.error("Error saving all user puzzle items to Redis: userId={}, count={}",
            userId, allPuzzleItems.size(), e))
        .onErrorResume(e -> Mono.just(userId).then());
  }

}
