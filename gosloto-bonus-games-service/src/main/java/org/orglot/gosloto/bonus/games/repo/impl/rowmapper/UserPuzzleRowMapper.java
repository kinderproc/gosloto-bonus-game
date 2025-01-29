package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.orglot.gosloto.bonus.games.model.UserPuzzle;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;

public class UserPuzzleRowMapper implements RowMapper<UserPuzzle> {
  @Override
  public UserPuzzle mapRow(ResultSet rs, int rowNum) throws SQLException {
    UserPuzzle item = new UserPuzzle();
    item.setId(rs.getLong("id"));
    item.setPuzzleId(rs.getLong("puzzle_id"));
    item.setUserId(rs.getLong("user_id"));
    item.setCollected(rs.getBoolean("collected"));
    item.setCollectedCount(rs.getInt("collected_count"));
    item.setExchangeDate(toInstant(rs.getTimestamp("exchange_date")));
    return item;
  }

  private Instant toInstant(Timestamp date) {
    return Objects.isNull(date) ? null : date.toInstant();
  }
}
