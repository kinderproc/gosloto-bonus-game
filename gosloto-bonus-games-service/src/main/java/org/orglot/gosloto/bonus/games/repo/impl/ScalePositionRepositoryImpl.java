package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.ScalePositionRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.ScalePositionRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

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
    public Mono<List<ScalePosition>> findByGameType(BonusGameType gameType) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.query(ScalePositionRepositorySql.FIND_BY_GAME_TYPE,
                Map.of("game_type", gameType.name()),
                new ScalePositionRowMapper()));
    }

    @Override
    public Mono<ScalePosition> findById(Long id) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.queryForObject(ScalePositionRepositorySql.FIND_BY_ID,
                Map.of("id", id),
                new ScalePositionRowMapper()));
    }

    @Override
    public Mono<ScalePosition> findByGameTypeAndPrice(String gameType, Integer price) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.query(ScalePositionRepositorySql.FIND_BY_GAME_TYPE_AND_PRICE,
                Map.of("game_type", gameType, "price", price),
                new ScalePositionRowMapper()).stream().findFirst().orElse(null));
    }

    @Override
    public Mono<Integer> save(ScalePosition scalePosition) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.update(ScalePositionRepositorySql.SAVE,
                ScalePositionRowMapper.toSqlParameterSource(scalePosition)));
    }

}
