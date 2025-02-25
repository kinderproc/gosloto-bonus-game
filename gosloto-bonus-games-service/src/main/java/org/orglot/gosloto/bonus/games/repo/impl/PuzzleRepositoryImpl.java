package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleRepositorySql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Repository
@AllArgsConstructor
public class PuzzleRepositoryImpl implements PuzzleRepository {

  private final DatabaseClient databaseClient;

  @Override
  public Mono<Puzzle> findById(Long id) {
    return databaseClient.sql(PuzzleRepositorySql.FIND_BY_ID)
        .bind("id", id)
        .map(PuzzleRowMapper.MAPPING_FUNCTION)
        .one();
  }

  @Override
  public Flux<Puzzle> findAllByRarityCollected() {
    return databaseClient.sql(PuzzleRepositorySql.FIND_ALL_BY_RARITY_COLLECTED)
        .map(PuzzleRowMapper.MAPPING_FUNCTION)
        .all();
  }

}
