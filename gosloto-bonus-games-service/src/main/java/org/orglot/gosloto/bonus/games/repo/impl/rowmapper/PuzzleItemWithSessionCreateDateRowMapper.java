package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.apache.commons.lang3.StringUtils;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class PuzzleItemWithSessionCreateDateRowMapper implements RowMapper<PuzzleItemWithSessionCreateDate> {
    @Override
    public PuzzleItemWithSessionCreateDate mapRow(ResultSet rs, int rowNum) throws SQLException {
        PuzzleItemWithSessionCreateDate item = new PuzzleItemWithSessionCreateDate();
        item.setPuzzleItemId(rs.getString("puzzle_item_id"));
        item.setPuzzleId(rs.getLong("puzzle_id"));
        item.setUrl(rs.getString("url"));
        item.setSessionCreateDate(rs.getDate("session_create_date"));
        item.setUserId(rs.getLong("user_id"));
        item.setSessionState(StringUtils.isNotBlank(rs.getString("session_state")) ?
                SessionState.valueOf(rs.getString("session_state")) : null);
        return item;
    }
}
