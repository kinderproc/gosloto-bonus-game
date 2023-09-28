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
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    public UserSession findByGameTypeAndSessionState(long userId,
                                                     @NonNull Game gameType,
                                                     @NonNull SessionState sessionState) {

        var list = namedJdbcTemplate.query(UserSessionRepositorySql.findBySessionStateAndGameType,
                Map.of("user_id", userId, "game_type", gameType.name(), "session_state", sessionState.name()),
                new UserSessionRowMapper());
        return list.size() == 1 ? list.get(0) : null;
    }

    @Override
    public void updateSessionState(UUID uuid, @NotNull SessionState sessionState) {
        namedJdbcTemplate.update(UserSessionRepositorySql.updateSessionState, Map.of("uuid", uuid,
                "session_state", sessionState.name()));
    }

    @Override
    public UUID createUserSession(UserSession us) {
        UUID uuid = UUID.randomUUID();
        Map<String, Object> map = new HashMap<>();
        map.put("uuid", uuid);
        map.put("user_id", us.getUserId());
        map.put("game_type", us.getGameType());
        map.put("session_state", SessionState.START.name());
        map.put("puzzle_item_id", us.getPuzzleItemId());
        int res = namedJdbcTemplate.update(UserSessionRepositorySql.createUserSession, map);
        return res == 1 ? uuid : null;
    }

    @Override
    public long updateUserSessionTicket(UUID sessionUUID, long ticketId) {
        return namedJdbcTemplate.update(UserSessionRepositorySql.updateSessionTicket,
                Map.of("uuid", sessionUUID, "ticket_id", ticketId));
    }

    @Override
    public UserSession findByUUID(UUID sessionUUID) {
        return namedJdbcTemplate.queryForObject(UserSessionRepositorySql.findById, Map.of("uuid", sessionUUID),
                new UserSessionRowMapper());
    }

    @Override
    public List<UserSession> findBySessionState(Long userId, SessionState sessionState) {
        return namedJdbcTemplate.query(UserSessionRepositorySql.findBySessionState, Map.of("user_id", userId,
                "session_state", sessionState.name()), new UserSessionRowMapper());
    }

    @Override
    public UserSession findByUserIdAndPuzzleItemId(long userId, String puzzleItemId) {
        List<UserSession> sessions = namedJdbcTemplate.query(UserSessionRepositorySql.findByUserIdAndPuzzleItemId,
                Map.of("user_id", userId, "puzzle_item_id", puzzleItemId),
                new UserSessionRowMapper());
        return sessions.size() > 0 ? sessions.get(0) : null;
    }

    @Override
    public void endUserSession(UUID uuid, Integer prize) {
        namedJdbcTemplate.update(UserSessionRepositorySql.endUserSession,
                Map.of("session_state", SessionState.COMPLETED.name(), "prize", prize, "uuid", uuid));
    }

}
