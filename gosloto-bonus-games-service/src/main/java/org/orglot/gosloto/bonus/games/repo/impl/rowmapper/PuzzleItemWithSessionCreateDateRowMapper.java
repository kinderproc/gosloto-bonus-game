package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class PuzzleItemWithSessionCreateDateRowMapper implements RowMapper<PuzzleItemWithSessionCreateDate> {
    @Override
    public PuzzleItemWithSessionCreateDate mapRow(ResultSet rs, int rowNum) throws SQLException {
        PuzzleItemWithSessionCreateDate item = new PuzzleItemWithSessionCreateDate();
        item.setPuzzleItemId(rs.getString("puzzle_item_id"));
        item.setPuzzleId(rs.getInt("puzzle_id"));
        item.setGameType(rs.getString("game_type"));
        item.setUrl(rs.getString("url"));
        item.setSessionCreateDate(rs.getDate("session_create_date"));
        return item;
    }
}
