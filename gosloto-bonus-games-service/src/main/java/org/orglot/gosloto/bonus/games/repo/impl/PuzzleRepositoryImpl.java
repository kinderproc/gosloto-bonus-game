package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class PuzzleRepositoryImpl implements PuzzleRepository {

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public PuzzleRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate") NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    @Override
    public Long save(Puzzle puzzle) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        namedParameterJdbcTemplate.update(PuzzleRepositorySql.save,
                PuzzleRowMapper.toSqlParameterSource(puzzle),
                keyHolder);
        return (Long) keyHolder.getKeys().get("id");
    }

    @Override
    public Puzzle findById(Long id) {
        return namedParameterJdbcTemplate.queryForObject(PuzzleRepositorySql.findById, Map.of("id", id), new PuzzleRowMapper());
    }

    @Override
    public List<Puzzle> findByIds(Set<Long> ids) {
        return namedParameterJdbcTemplate.query(PuzzleRepositorySql.findByIds, Map.of("ids", ids), new PuzzleRowMapper());
    }

    @Override
    public List<Puzzle> findAll() {
        return namedParameterJdbcTemplate.query(PuzzleRepositorySql.findAll, new PuzzleRowMapper());
    }
}
