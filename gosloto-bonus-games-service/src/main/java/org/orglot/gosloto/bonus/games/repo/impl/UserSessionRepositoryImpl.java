package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.NonNull;
import org.jetbrains.annotations.NotNull;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.UserSessionRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.UserSessionRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class UserSessionRepositoryImpl implements UsersSessionsRepository {

    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public UserSessionRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate") NamedParameterJdbcTemplate namedJdbcTemplate) {
        this.namedJdbcTemplate = namedJdbcTemplate;
    }

    @Override
    public List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull Game gameType) {
        return namedJdbcTemplate.query(UserSessionRepositorySql.findByUserIdAndGameType,
                Map.of("game_type", gameType.name(), "user_id", userId), new UserSessionRowMapper());
    }

    @Override
    public UserSession findBySessionState(long userId,
                                          @NonNull Game gameType,
                                          @NonNull SessionState sessionState) {

        var list = namedJdbcTemplate.query(UserSessionRepositorySql.findBySessionState,
                Map.of("user_id", userId, "game_type", gameType.name(), "session_state", sessionState.name()),
                new UserSessionRowMapper());
        return list.size() == 1 ? list.get(0) : null;
    }

    @Override
    public void updateSessionState(long id, @NotNull SessionState sessionState) {
        namedJdbcTemplate.update(UserSessionRepositorySql.updateSessionState, Map.of("id", id, "session_state", sessionState.name()));
    }

    @Override
    public long createUserSession(UserSession us) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        Map<String, Object> map = new HashMap<>();
        map.put("user_id", us.getUserId());
        map.put("game_type", us.getGameType());
        map.put("session_state", SessionState.START.name());
        map.put("puzzle_item_id", us.getPuzzleItemId());
        int res = namedJdbcTemplate.update(UserSessionRepositorySql.createUserSession, new MapSqlParameterSource(map), keyHolder);
        return res == 1 ? Objects.requireNonNull(keyHolder.getKey()).longValue() : -1L;
    }

    @Override
    public long updateUserSessionTicket(long sessionId, long ticketId) {
        return namedJdbcTemplate.update(UserSessionRepositorySql.updateSessionTicket,
                Map.of("id", sessionId, "ticket_id", ticketId));
    }

    @Override
    public UserSession findById(long sessionId) {
        return namedJdbcTemplate.queryForObject(UserSessionRepositorySql.findById, Map.of("id", sessionId), new UserSessionRowMapper());
    }
}
