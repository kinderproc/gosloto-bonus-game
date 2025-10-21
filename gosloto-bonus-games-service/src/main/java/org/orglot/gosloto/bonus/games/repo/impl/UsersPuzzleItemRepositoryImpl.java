package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.puzzle.UserPuzzleItem;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.impl.sql.UsersPuzzleItemRepositorySql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Repository
@AllArgsConstructor
public class UsersPuzzleItemRepositoryImpl implements UsersPuzzleItemRepository {

  private final DatabaseClient databaseClient;

  @Override
  public Mono<Integer> save(long puzzleItemId, long puzzleId, long userId) {
    return databaseClient.sql(UsersPuzzleItemRepositorySql.SAVE)
        .bind("puzzle_item_id", puzzleItemId)
        .bind("puzzle_id", puzzleId)
        .bind("user_id", userId)
        .fetch()
        .rowsUpdated();
  }

  @Override
  public Mono<Integer> deleteAllByPuzzleIdAndUserId(long puzzleId, long userId) {
    return databaseClient.sql(UsersPuzzleItemRepositorySql.DELETE)
        .bind("puzzle_id", puzzleId)
        .bind("user_id", userId)
        .fetch()
        .rowsUpdated();
  }

  @Override
  public Flux<UserPuzzleItem> getUserPuzzleItems(long userId, long puzzleId) {
    return databaseClient.sql(UsersPuzzleItemRepositorySql.GET_USER_PUZZLE_ITEMS)
        .bind("puzzle_id", puzzleId)
        .bind("user_id", userId)
        .map((row, rowMetaData) -> UserPuzzleItem.builder()
            .userId(row.get("user_id", Long.class))
            .puzzleId(row.get("puzzle_id", Long.class))
            .puzzleItemId(row.get("puzzle_item_id", Long.class))
            .build())
        .all();
  }

  @Override
  public Flux<UserPuzzleItem> getAllUserPuzzleItems(long userId) {
    return databaseClient.sql(UsersPuzzleItemRepositorySql.GET_ALL_USER_PUZZLE_ITEMS)
        .bind("user_id", userId)
        .map((row, rowMetaData) -> UserPuzzleItem.builder()
            .userId(row.get("user_id", Long.class))
            .puzzleId(row.get("puzzle_id", Long.class))
            .puzzleItemId(row.get("puzzle_item_id", Long.class))
            .build())
        .all();
  }

}
