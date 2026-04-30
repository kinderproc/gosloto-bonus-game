package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.repo.VisualisationUserGameRepository;
import org.orglot.gosloto.bonus.games.repo.impl.sql.VisualisationUserGameSql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.Objects;
import java.util.UUID;

@Repository
@Slf4j
@RequiredArgsConstructor
public class VisualisationUserGameRepositoryImpl implements VisualisationUserGameRepository {

  private final DatabaseClient databaseClient;

  @Override
  public Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType) {
    return databaseClient.sql(VisualisationUserGameSql.FIND_ACTIVE_SESSION_BY_USER)
        .bind("userId", userId)
        .bind("gameType", gameType)
        .map((row, meta) -> VisualisationUserGameEntity.builder()
            .id(row.get("id", Long.class))
            .sessionId(Objects.requireNonNull(row.get("session_id", java.util.UUID.class)).toString())
            .gameType(row.get("game_type", String.class))
            .userId(row.get("user_id", Long.class))
            .drawId(row.get("draw_id", Long.class))
            .combinations(row.get("combinations", String.class))
            .cellRewards(row.get("cell_rewards", String.class))
            .status(row.get("status", String.class))
            .createdDate(row.get("created_date", Date.class))
            .rewards(row.get("rewards", String.class))
            .build())
        .one()
        .doOnError(e -> log.debug("error when getVisualisationUserGameSession {}", e.getMessage()));
  }

  @Override
  public Mono<String> findStatusByUserIdAndDrawId(Long userId, Long drawId) {
    return databaseClient.sql(VisualisationUserGameSql.FIND_STATUS_BY_USER_AND_DRAW)
        .bind("userId", userId)
        .bind("drawId", drawId)
        .map((row, meta) -> row.get("status", String.class))
        .one()
        .doOnError(e -> log.debug("error when existsByUserIdAndDrawId {}", e.getMessage()));
  }

  @Override
  public Mono<Void> save(VisualisationUserGameEntity entity) {
    return databaseClient.sql(VisualisationUserGameSql.INSERT)
        .bind("sessionId", entity.getSessionId())
        .bind("gameType", entity.getGameType())
        .bind("userId", entity.getUserId())
        .bind("drawId", entity.getDrawId())
        .bind("combinations", entity.getCombinations())
        .bind("cellRewards", entity.getCellRewards())
        .bind("status", entity.getStatus())
        .then()
        .doOnError(e -> log.debug("error when save visualization_user_games {}", e.getMessage()));
  }

  @Override
  public Mono<Void> updateStatus(Long id, String status) {
    return databaseClient.sql(VisualisationUserGameSql.UPDATE_STATUS)
        .bind("id", id)
        .bind("status", status)
        .then()
        .doOnError(e -> log.debug("error when updateStatus visualization_user_games {}", e.getMessage()));
  }

  @Override
  public Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId, Long userId) {
    return databaseClient.sql(VisualisationUserGameSql.FIND_BY_SESSION_AND_ACTIVE_STATUS)
        .bind("sessionId", sessionId)
        .bind("userId", userId)
        .map((row, meta) -> VisualisationUserGameEntity.builder()
            .id(row.get("id", Long.class))
            .sessionId(Objects.requireNonNull(row.get("session_id", UUID.class)).toString())
            .gameType(row.get("game_type", String.class))
            .userId(row.get("user_id", Long.class))
            .drawId(row.get("draw_id", Long.class))
            .combinations(row.get("combinations", String.class))
            .cellRewards(row.get("cell_rewards", String.class))
            .status(row.get("status", String.class))
            .createdDate(row.get("created_date", Date.class))
            .rewards(row.get("rewards", String.class))
            .build())
        .one()
        .doOnError(e -> log.error("error when findBySessionIdAndActiveStatus: {}", e.getMessage()));
  }

  @Override
  public Mono<Void> updateCellRewards(String sessionId, String cellRewards) {
    return databaseClient.sql(VisualisationUserGameSql.UPDATE_CELL_REWARDS)
        .bind("sessionId", sessionId)
        .bind("cellRewards", cellRewards)
        .then()
        .doOnError(e -> log.error("error when updateCellRewards: {}", e.getMessage()));
  }

  @Override
  public Mono<Void> updateRewards(String sessionId, String rewards) {
    return databaseClient.sql(VisualisationUserGameSql.UPDATE_REWARDS)
        .bind("sessionId", sessionId)
        .bind("rewards", rewards)
        .then()
        .doOnError(e -> log.error("error when updateRewards: {}", e.getMessage()));
  }
}
