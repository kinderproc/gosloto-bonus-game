package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.orglot.gosloto.bonus.games.repo.UsersPuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.UserPuzzleRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.UsersPuzzleRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Component
public class UsersPuzzleRepositoryImpl implements UsersPuzzleRepository {

  private final NamedParameterJdbcTemplate namedJdbcTemplate;

  public UsersPuzzleRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate") NamedParameterJdbcTemplate namedJdbcTemplate) {
    this.namedJdbcTemplate = namedJdbcTemplate;
  }

  @Override
  public Mono<Void> save(@NonNull UserPuzzle userPuzzle) {
    return Mono.fromCallable(() -> {
      Map<String, Object> map = new HashMap<>();
      map.put("puzzle_id", userPuzzle.getPuzzleId());
      map.put("user_id", userPuzzle.getUserId());
      map.put("collected_count", userPuzzle.getCollectedCount());
      map.put("collected", userPuzzle.getCollected());
      map.put("exchange_date", userPuzzle.getExchangeDate());
      return namedJdbcTemplate.update(UsersPuzzleRepositorySql.SAVE, map);
    }).then();
  }

  @Override
  public Mono<Void> updateCollectedStatusTrue(Long userId, Long puzzleId) {
    return Mono.fromCallable(() -> {
      Map<String, Object> map = new HashMap<>();
      map.put("puzzle_id", puzzleId);
      map.put("user_id", userId);
      return namedJdbcTemplate.update(UsersPuzzleRepositorySql.UPDATE_COLLECTED_STATUS_TRUE, map);
    }).then();
  }

  @Override
  public Mono<UserPuzzle> findByUserIdAndPuzzleId(Long userId, Long puzzleId) {
    return Mono.fromCallable(() -> namedJdbcTemplate.query(UsersPuzzleRepositorySql.SELECT_BY_PUZZLE_AND_USER,
          Map.of("puzzle_id", puzzleId, "user_id", userId), new UserPuzzleRowMapper()))
        .flatMapMany(Flux::fromIterable)
        .next();
  }

  @Override
  public Mono<Boolean> exist(Long userId, Long puzzleId) {
    return Mono.fromCallable(() -> {
      var result = namedJdbcTemplate.query(UsersPuzzleRepositorySql.SELECT_BY_PUZZLE_AND_USER,
          Map.of("puzzle_id", puzzleId,
              "user_id", userId), new UserPuzzleRowMapper());
      return result.size() > 0;
    });
  }

  @Override
  public Mono<Boolean> existCollected(Long userId, Long puzzleId) {
    return Mono.fromCallable(() -> {
      var result = namedJdbcTemplate.query(UsersPuzzleRepositorySql.EXIST_COLLECTED,
          Map.of("puzzle_id", puzzleId,
              "user_id", userId), new UserPuzzleRowMapper());
      return result.size() > 0;
    });
  }

  @Override
  public Mono<Integer> updateCollectedStatusFalseAndIncrementCollectedCount(Long userId, Long puzzleId) {
    return Mono.fromCallable(() -> {
      Map<String, Object> map = new HashMap<>();
      map.put("puzzle_id", puzzleId);
      map.put("user_id", userId);
      return namedJdbcTemplate.update(UsersPuzzleRepositorySql.UPDATE_COLLECTED_STATUS_FALSE_AND_INCREMENT_COLLECTED_COUNT, map);
    });
  }
}
