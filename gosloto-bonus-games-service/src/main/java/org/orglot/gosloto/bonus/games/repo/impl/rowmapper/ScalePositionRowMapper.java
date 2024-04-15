package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import com.google.common.base.Splitter;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.stream.Collectors;

public class ScalePositionRowMapper implements RowMapper<ScalePosition> {
    @Override
    public ScalePosition mapRow(ResultSet rs, int rowNum) throws SQLException {
        if (rs.getRow() <= 0) {
            return null;
        }
        ScalePosition sp = new ScalePosition();
        sp.setId(rs.getLong("id"));
        sp.setPrice(rs.getInt("price"));
        sp.setGameType(rs.getString("game_type"));
        sp.setScale(toMap(rs.getString("scale")));
        return sp;
    }

    public static SqlParameterSource toSqlParameterSource(ScalePosition scalePosition) {
        return new MapSqlParameterSource(Map.of("game_type", scalePosition.getGameType(),
                "scale", toStr(scalePosition.getScale()),
                "price", scalePosition.getPrice()));
    }

    private static String toStr(Map<String, String> scale) {
        return scale.entrySet().stream().map(entry -> entry.getKey() + ":" + entry.getValue()).collect(Collectors.joining(","));
    }

    private Map<String, String> toMap(String value) {
        return Splitter.on(",")
                .withKeyValueSeparator(":")
                .split(value);
    }
}
