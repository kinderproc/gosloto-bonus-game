package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class UserSessionRowMapper implements RowMapper<UserSession> {
    @Override
    public UserSession mapRow(ResultSet rs, int rowNum) throws SQLException {
        UserSession us = new UserSession();
        us.setUuid(UUID.fromString(rs.getString("uuid")));
        us.setUserId(rs.getLong("user_id"));
        us.setGameType(rs.getString("game_type"));
        us.setSessionState(SessionState.valueOf(rs.getString("session_state")));
        us.setPuzzleItemId(rs.getString("puzzle_item_id"));
        us.setCreateDate(rs.getTimestamp("create_date"));
        us.setUpdateDate(rs.getTimestamp("update_date"));
        us.setScalePositionId(rs.getLong("scale_position_id"));
        us.setBet(rs.getString("bet"));

        int prize = rs.getInt("prize");
        if (!rs.wasNull()) {
            us.setPrize(prize);
        }
        Long ticketId = rs.getLong("ticket_id");
        if (!rs.wasNull()) {
            us.setTicketId(ticketId);
        }
        return us;
    }
}
