package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleItemWithSessionCreateDateRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleItemRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class PuzzleItemRepositoryImpl implements PuzzleItemRepository {

    public static final String DB_NAME = "puzzle_items";
    public static final String FIELDS_ORDER = "scale_position_id, puzzle_item_id, puzzle_id, url";

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public PuzzleItemRepositoryImpl(@Qualifier("bonusGamesJdbcTemplate") JdbcTemplate jdbcTemplate,
                                    @Qualifier("bonusGamesNamedParameterJdbcTemplate")
                                            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    @Override
    public List<PuzzleItem> findByScalePositionIdAndExcludePuzzleItemIds(Long scalePositionId, List<String> puzzleItemIds) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where scale_position_id = ? and " +
                    "not (puzzle_item_id = ANY (?))";
            var ps = connection.prepareStatement(sql);
            ps.setLong(1, scalePositionId);

            Array array = connection.createArrayOf("varchar", puzzleItemIds.toArray());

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
    public List<PuzzleItem> findByIds(List<String> ids) {
        return jdbcTemplate.execute((Connection connection) -> {
            String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where puzzle_item_id = ANY (?)";
            PreparedStatement st = connection.prepareStatement(sql);

            Array array = connection.createArrayOf("varchar", ids.toArray());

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
    public List<PuzzleItemWithSessionCreateDate> findAllByUserCompleted(Long userId) {
            return namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.findAllByUserCompleted,
                    Map.of("user_id", userId, "session_state", SessionState.COMPLETED.name()),
                    new PuzzleItemWithSessionCreateDateRowMapper());
    }

    @Override
    public void save(PuzzleItem puzzleItem) {
        namedParameterJdbcTemplate.update(PuzzleItemRepositorySql.save,
                Map.of("scale_position_id", puzzleItem.getScalePositionId(),
                        "puzzle_item_id", puzzleItem.getPuzzleItemId(),
                        "puzzle_id", puzzleItem.getPuzzleId(),
                        "url", puzzleItem.getUrl()
                ));
    }

    @Override
    public PuzzleItem findById(String id) {
        String sql = "select " + FIELDS_ORDER + " from " + DB_NAME + " where puzzle_item_id= ?";
        return jdbcTemplate.queryForObject(sql, new Object[]{id}, (rs, rowNum) -> build(rs));
    }

    protected PuzzleItem build(ResultSet set) throws SQLException {
        return PuzzleItem.builder()
                .scalePositionId(set.getLong(1))
                .puzzleItemId(set.getString(2))
                .puzzleId(set.getInt(3))
                .url(set.getString(4))
                .build();
    }
}
