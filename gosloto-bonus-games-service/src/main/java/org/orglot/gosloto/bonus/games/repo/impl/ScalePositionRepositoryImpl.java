package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.ScalePositionRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.ScalePositionRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ScalePositionRepositoryImpl implements ScalePositionRepository {

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public ScalePositionRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate")
                                               NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    @Override
    public List<ScalePosition> findByGameType(Game gameType) {
        return namedParameterJdbcTemplate.query(ScalePositionRepositorySql.findByGameType,
                Map.of("game_type", gameType.name()),
                new ScalePositionRowMapper());
    }

    @Override
    public ScalePosition findById(Long id) {
        return namedParameterJdbcTemplate.queryForObject(ScalePositionRepositorySql.findById,
                Map.of("id", id),
                new ScalePositionRowMapper());
    }

    @Override
    public ScalePosition findByPriceAndGame(Integer price, Game game) {
        return namedParameterJdbcTemplate.queryForObject(ScalePositionRepositorySql.findByPriceAndGameType,
                Map.of("price", price, "game_type", game.name()),
                new ScalePositionRowMapper());
    }

    @Override
    public int save(ScalePosition scalePosition) {
        return namedParameterJdbcTemplate.update(ScalePositionRepositorySql.save,
                ScalePositionRowMapper.toSqlParameterSource(scalePosition));
    }

}
