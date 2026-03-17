package org.orglot.gosloto.bonus.games.repo.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.repo.VisualisationUserGameRepository;
import org.orglot.gosloto.bonus.games.repo.impl.sql.VisualisationUserGameSql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Repository
@Slf4j
@RequiredArgsConstructor
public class VisualisationUserGameRepositoryImpl implements VisualisationUserGameRepository {

  private final DatabaseClient databaseClient;

  @Override
  public Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType) {
    return databaseClient.sql(VisualisationUserGameSql.FIND_BY_USER)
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
            .build())
        .one()
        .doOnError(e -> log.debug("error when getVisualisationUserGameSession {}", e.getMessage()));
  }

  @Override
  public Mono<Boolean> existsByUserIdAndDrawId(Long userId, Long drawId) {
    return databaseClient.sql(VisualisationUserGameSql.EXISTS_BY_USER_AND_DRAW)
        .bind("userId", userId)
        .bind("drawId", drawId)
        .map((row, meta) -> Boolean.TRUE.equals(row.get("exists_flag", Boolean.class)))
        .one()
        .defaultIfEmpty(false)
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
  public Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId) {
    return databaseClient.sql(VisualisationUserGameSql.FIND_BY_SESSION_AND_ACTIVE_STATUS)
        .bind("sessionId", sessionId)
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
            .build())
        .one()
        .doOnError(e -> log.error("error when findBySessionIdAndActiveStatus: {}", e.getMessage()));
  }

  @Override
  public Mono<Void> markCellRewardCollected(String sessionId, String barCode, Integer number) {
    return databaseClient.sql(VisualisationUserGameSql.MARK_CELL_REWARD_COLLECTED)
        .bind("sessionId", sessionId)
        .bind("barCode", barCode)
        .bind("number", number)
        .then()
        .doOnError(e -> log.error("error when markCellRewardCollected: {}", e.getMessage()));
  }

  @Override
  public Mono<Void> addCellReward(String sessionId, String barCode, Integer number,
                                  Long rewardRuleId, String reward) {
    ObjectMapper om = new ObjectMapper();
    try {
      Map<String, Object> cell = new LinkedHashMap<>();
      cell.put("number", number);
      cell.put("reward_rule_id", rewardRuleId);
      cell.put("reward_source", reward);
      cell.put("is_collected", false);
      String newCellJson = om.writeValueAsString(cell);
      return databaseClient.sql(VisualisationUserGameSql.ADD_CELL_REWARD)
          .bind("sessionId", sessionId)
          .bind("barCode", barCode)
          .bind("cell", newCellJson)
          .then()
          .doOnError(e -> log.error("error when addCellReward: {}", e.getMessage()));
    } catch (JsonProcessingException e) {
      return Mono.error(new RuntimeException("Failed to serialize cell reward", e));
    }
  }
}
