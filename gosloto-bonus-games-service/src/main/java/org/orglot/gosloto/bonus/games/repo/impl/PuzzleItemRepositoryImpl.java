package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PuzzleItemRepositoryImpl implements PuzzleItemRepository {

    public static final String DB_NAME = "puzzle_items";
    public static final String FIELDS_ORDER = "id, game_type, scale_position_id, puzzle_item_value, puzzle_id, url";

    @Qualifier("bonusGamesJdbcTemplate")
    private final JdbcTemplate jdbcTemplate;

    public PuzzleItemRepositoryImpl(JdbcTemplate bonusGamesJdbcTemplate) {
        this.jdbcTemplate = bonusGamesJdbcTemplate;
    }

    @Override
    public List<PuzzleItem> findByScalePositionIdAndExcludePuzzleItemIds(Long scalePositionId, List<Long> puzzleItemIds) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where scale_position_id = ? and " +
                    "not (id = ANY (?))";
            var ps = connection.prepareStatement(sql);
            ps.setLong(1, scalePositionId);

            Array array = connection.createArrayOf("bigint", puzzleItemIds.toArray());

            ps.setArray(2, array);

            var rs = ps.executeQuery();
            List<PuzzleItem> puzzleItems = new ArrayList();

            while (rs.next()) {
                PuzzleItem puzzleItem = build(rs);
                puzzleItems.add(puzzleItem);
            }
            return puzzleItems;
        });
    }

    @Override
    public List<PuzzleItem> findByIds(List<Long> ids) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where id = ANY (?)";
            PreparedStatement st = connection.prepareStatement(sql);

            Array array = connection.createArrayOf("bigint", ids.toArray());

            st.setArray(1, array);
            ResultSet rs = st.executeQuery();
            List<PuzzleItem> puzzleItems = new ArrayList();

            while (rs.next()) {
                PuzzleItem puzzleItem = build(rs);
                puzzleItems.add(puzzleItem);
            }
            return puzzleItems;
        });
    }

    @Override
    public PuzzleItem findById(Long id) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where id= ?";
            PreparedStatement st = connection.prepareStatement(sql);
            st.setLong(1, id);
            ResultSet rs = st.executeQuery();
            return build(rs);
        });
    }

    protected PuzzleItem build(ResultSet set) throws SQLException {
        return PuzzleItem.builder()
                .id(set.getLong(1))
                .gameType(set.getString(2))
                .scalePositionId(set.getLong(3))
                .puzzleItemValue(set.getString(4))
                .puzzleId(set.getInt(5))
                .url(set.getString(6))
                .build();
    }
}
