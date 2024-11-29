package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class PuzzleItemRowMapper implements RowMapper<PuzzleItem> {
    @Override
    public PuzzleItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        PuzzleItem item = new PuzzleItem();
        item.setId(rs.getLong("id"));
        item.setPuzzleId(rs.getLong("puzzle_id"));
        item.setPuzzleItemId(rs.getString("puzzle_item_id"));
        item.setUrl(rs.getString("url"));
        return item;
    }
}
