package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
public class UserSessionRowMapper implements RowMapper<UserSession> {

    private static final String REGEX_ARRAY_FORMAT = "[\\[,\\]]+";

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
        us.setBet(rs.getString("bet"));
        us.setLastPrize(getInt(rs, "last_prize"));
        String prize = rs.getString("prize");
        if (!rs.wasNull()) {
            List<Integer> values = new ArrayList<>();
            prize = prize.replaceAll(REGEX_ARRAY_FORMAT, "");
            String[] prizes = prize.split("\\s+");
            for (String s : prizes) {
                values.add(Integer.valueOf(s));
            }
            us.setPrize(values);
        }
        return us;
    }

    private Integer getInt(ResultSet rs, String fieldName) throws SQLException {
        int colValue = rs.getInt(fieldName);
        if (rs.wasNull()) {
            return null;
        }
        return colValue;
    }
}
