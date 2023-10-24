package org.orglot.gosloto.bonus.games.repo.impl;

import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleItemRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.PuzzleItemWithSessionCreateDateRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PuzzleItemRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static org.orglot.gosloto.bonus.games.service.PuzzleItemService.ITEMS_SIZE;
import static org.orglot.gosloto.bonus.games.service.PuzzleItemService.PUZZLE_SIZE;

@Component
public class PuzzleItemRepositoryImpl implements PuzzleItemRepository {
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public PuzzleItemRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate")
                                            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    /**
     * limit - минимальное кол-во (51) для того чтобы точно получить итемы из 3 разных пазлов
     * @param userId
     * @param game
     * @return
     */
    @Override
    public List<PuzzleItem> findAllByUserNotUsed(Long userId, Game game) {
        return namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.findAllByUserNotCompleted,
                Map.of("user_id", userId,
                        "game_type", game.name(),
                        "limit", ITEMS_SIZE * (PUZZLE_SIZE - 1) + 1),
                new PuzzleItemRowMapper());
    }

    @Override
    public List<PuzzleItemWithSessionCreateDate> findAllByUserCompleted(Long userId) {
            return namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.findAllByUserCompleted,
                    Map.of("user_id", userId, "session_state", List.of(SessionState.COMPLETED.name(), SessionState.EXPIRED.name())),
                    new PuzzleItemWithSessionCreateDateRowMapper());
    }

    @Override
    public List<PuzzleItemWithSessionCreateDate> findAllPuzzleWithOtherBonusTables() {
        return namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.findAllPuzzleWithOtherBonusTables,
                new PuzzleItemWithSessionCreateDateRowMapper());
    }

    @Override
    public void save(PuzzleItem puzzleItem) {
        namedParameterJdbcTemplate.update(PuzzleItemRepositorySql.save,
                Map.of("puzzle_item_id", puzzleItem.getPuzzleItemId(),
                        "puzzle_id", puzzleItem.getPuzzleId(),
                        "url", puzzleItem.getUrl()
                ));
    }

    @Override
    public PuzzleItem findById(String id) {
        return namedParameterJdbcTemplate.queryForObject(PuzzleItemRepositorySql.findById,
                Map.of("puzzle_item_id", id),
                new PuzzleItemRowMapper());
    }

}
