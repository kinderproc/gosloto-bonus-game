package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class PuzzleRepositoryImpl implements PuzzleRepository {

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public PuzzleRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate") NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    @Override
    public Mono<Long> save(Puzzle puzzle) {
        return Mono.fromCallable(() -> {
            GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
            namedParameterJdbcTemplate.update(PuzzleRepositorySql.SAVE,
                    PuzzleRowMapper.toSqlParameterSource(puzzle),
                    keyHolder);
            return (Long) keyHolder.getKeys().get("id");
        });
    }

    @Override
    public Mono<Puzzle> findById(Long id) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.queryForObject(PuzzleRepositorySql.FIND_BY_ID, Map.of("id", id),
                new PuzzleRowMapper()));
    }

    @Override
    public Mono<List<Puzzle>> findAll() {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.query(PuzzleRepositorySql.FIND_ALL, new PuzzleRowMapper()));
    }

    @Override
    public Mono<List<Puzzle>> findAllByUserId(Long userId) {
        return Mono.fromCallable(() -> namedParameterJdbcTemplate.query(PuzzleRepositorySql.FIND_ALL_BY_USER_ID,
            Map.of("user_id", userId),
            new PuzzleRowMapper()));
    }
}
