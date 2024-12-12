package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public class PuzzleRowMapper implements RowMapper<Puzzle> {
    @Override
    public Puzzle mapRow(ResultSet rs, int rowNum) throws SQLException {
        Puzzle puzzle = new Puzzle();
        puzzle.setId(rs.getLong("id"));
        puzzle.setGameType(BonusGameType.valueOf(rs.getString("game_type")));
        puzzle.setUrl(rs.getString("url"));
        puzzle.setName(rs.getString("name"));
        puzzle.setRarity(rs.getString("rarity"));
        puzzle.setPrize(rs.getInt("prize"));
        puzzle.setType(rs.getString("type"));
        puzzle.setCollected(rs.getInt("collected_count"));
        puzzle.setStatus(rs.getBoolean("collected"));
        return puzzle;
    }

    public static SqlParameterSource toSqlParameterSource(Puzzle puzzle) {
        return new MapSqlParameterSource(Map.of("game_type", puzzle.getGameType().name(), "url", puzzle.getUrl()));
    }
}
