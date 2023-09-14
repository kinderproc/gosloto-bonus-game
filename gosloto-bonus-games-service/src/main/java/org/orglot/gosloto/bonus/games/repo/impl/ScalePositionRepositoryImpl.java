package org.orglot.gosloto.bonus.games.repo.impl;

import com.google.common.base.Splitter;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ScalePositionRepositoryImpl implements ScalePositionRepository {

    public static final String FIELDS_ORDER = "id, game_type, price, prize, scale, mark";
    public static final String DB_NAME = "scale_positions";

    @Qualifier("bonusGamesJdbcTemplate")
    private final JdbcTemplate jdbcTemplate;

    public ScalePositionRepositoryImpl(JdbcTemplate bonusGamesJdbcTemplate) {
        this.jdbcTemplate = bonusGamesJdbcTemplate;
    }

    @Override
    public List<ScalePosition> findByGameType(Game gameType) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where game_type = ?";
            PreparedStatement st = connection.prepareStatement(sql);
            st.setString(1, gameType.name());
            ResultSet rs = st.executeQuery();
            List<ScalePosition> scalePositions = new ArrayList();

            while (rs.next()) {
                ScalePosition scalePosition = build(rs);
                scalePositions.add(scalePosition);
            }
            return scalePositions;
        });
    }

    @Override
    public ScalePosition findById(Long id) {
        String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where id= ?";
        return jdbcTemplate.queryForObject(sql, new Object[]{id}, (rs, rowNum) -> build(rs));
    }

    @Override
    public ScalePosition findByPuzzleItemId(String puzzleItemId) {
        String sql = "select " + FIELDS_ORDER + " from " + DB_NAME +
                " where id = (select scale_position_id from puzzle_items where puzzle_item_id = ?)";
        return jdbcTemplate.queryForObject(sql, new Object[]{puzzleItemId}, (rs, rowNum) -> build(rs));
    }

    protected ScalePosition build(ResultSet set) throws SQLException {
        return ScalePosition.builder()
                .id(set.getLong(1))
                .gameType(set.getString(2))
                .price(set.getInt(3))
                .prize(set.getInt(4))
                .scale(toMap(set.getString(5)))
                .mark(set.getInt(6))
                .build();
    }

    private Map<String, String> toMap(String value) {
        return Splitter.on(",")
                .withKeyValueSeparator(":")
                .split(value);
    }
}
