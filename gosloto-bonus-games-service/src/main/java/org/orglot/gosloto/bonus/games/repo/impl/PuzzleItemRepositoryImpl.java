package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleItemRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleItemWithSessionCreateDateRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleItemRepositorySql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Objects;

@Slf4j
@Repository
@AllArgsConstructor
public class PuzzleItemRepositoryImpl implements PuzzleItemRepository {

  private final DatabaseClient databaseClient;

  /**
   * Поиск случайного не выданного элемента пазла пользователя
   *
   * @param userId - идентификатор пользователя
   * @return элемент пазла или empty
   */
  @Override
  public Mono<PuzzleItem> findRandomByUserNotUsed(Long userId) {
    return databaseClient.sql(PuzzleItemRepositorySql.FIND_RANDOM_BY_USER_NOT_USED)
        .bind("user_id", userId)
        .map(PuzzleItemRowMapper.MAPPING_FUNCTION)
        .one();
  }

  /**
   * Поиск всех выданных элементов пазла пользователя с обогащенными данными о пазле и дате выдачи
   *
   * @param userId - идентификатор пользователя
   * @return элементы пазла или empty
   */
  @Override
  public Flux<PuzzleItemWithSessionCreateDate> findAllEnrichUser(Long userId, String rarityType) {

    var sql = (Objects.nonNull(rarityType)) ?
        PuzzleItemRepositorySql.FIND_ALL_ENRICH_USER_WITH_RARITY :
        PuzzleItemRepositorySql.FIND_ALL_ENRICH_USER_WITHOUT_RARITY;
    if (Objects.nonNull(rarityType)) {
      return databaseClient.sql(sql)
          .bind("user_id", userId)
          .bind("rarity_type", rarityType)
          .map(PuzzleItemWithSessionCreateDateRowMapper.MAPPING_FUNCTION)
          .all();
    }
    return databaseClient.sql(sql)
        .bind("user_id", userId)
        .map(PuzzleItemWithSessionCreateDateRowMapper.MAPPING_FUNCTION)
        .all();
  }


  /**
   * Создание элемента пазла
   *
   * @param puzzleItem - элемент пазла
   * @return количество измененных строк
   */
  @Override
  public Mono<Integer> save(PuzzleItem puzzleItem) {
    return databaseClient.sql(PuzzleItemRepositorySql.SAVE)
        .bind("position", puzzleItem.getPosition())
        .bind("puzzle_id", puzzleItem.getPuzzleId())
        .bind("url", puzzleItem.getUrl())
        .fetch()
        .rowsUpdated();
  }

}
