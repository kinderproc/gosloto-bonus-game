package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.NonNull;
import org.jetbrains.annotations.NotNull;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Component
public class UserSessionRepositoryImpl implements UsersSessionsRepository {

  public static final String FIELDS_ORDER = "id, user_id, game_type, session_state, ticket_id, puzzle_item_id, prize, " +
    "create_date, update_date";
  public static final String DB_NAME = "users_sessions";

  @Qualifier("bonusGamesJdbcTemplate")
  private final JdbcTemplate jdbcTemplate;

  public UserSessionRepositoryImpl(JdbcTemplate bonusGamesJdbcTemplate) {
    this.jdbcTemplate = bonusGamesJdbcTemplate;
  }

  @Override
  public List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull String gameType) {
    return jdbcTemplate.execute((Connection connection) -> {
      String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where game_type = ? and user_id = ?";
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, gameType);
      st.setLong(2, userId);

      ResultSet rs = st.executeQuery();
      List<UserSession> userSessions = new ArrayList();

      while (rs.next()) {
        UserSession userSession = build(rs);
        userSessions.add(userSession);
      }
      return userSessions;
    });
  }

  @Override
  public UserSession findBySessionState(long userId,
                                        @NonNull String gameType,
                                        @NonNull String sessionState) {
    return jdbcTemplate.execute((Connection connection) -> {
      String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where game_type = ? and user_id = ? and session_state = ?";
      PreparedStatement st = connection.prepareStatement(sql);
      st.setString(1, gameType);
      st.setLong(2, userId);
      st.setString(3, sessionState);

      ResultSet rs = st.executeQuery();
      UserSession userSession = null;
      while (rs.next()) {
        userSession = build(rs);
      }
      return userSession;
    });
  }

  @Override
  public void updateSessionState(long id, @NotNull String sessionState) {
    String updateQuery = "UPDATE " + DB_NAME + " SET session_state = ? WHERE id = ?";
    jdbcTemplate.update(updateQuery, sessionState, id);
  }

  protected UserSession build(ResultSet set) throws SQLException {
    return UserSession.builder()
      .id(set.getLong(1))
      .userId(set.getLong(2))
      .gameType(set.getString(3))
      .sessionState(set.getString(4))
      .ticketId(set.getLong(5))
      .puzzleItemId(set.getString(6))
      .prize(set.getInt(7))
      .createDate(set.getTimestamp(8))
      .updateDate(set.getTimestamp(9))
      .build();
  }
}
