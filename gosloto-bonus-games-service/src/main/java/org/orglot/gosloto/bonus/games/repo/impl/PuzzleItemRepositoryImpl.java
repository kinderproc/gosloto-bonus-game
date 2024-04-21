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
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class PuzzleItemRepositoryImpl implements PuzzleItemRepository {
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public PuzzleItemRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate")
                                            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    /**
     * limit - минимальное кол-во (51) для того чтобы точно получить итемы из 3 разных пазлов
     *
     * @param userId
     * @param game
     * @return
     */
    @Override
    public Mono<List<PuzzleItem>> findAllByUserNotUsed(Long userId, Game game) {
        return Mono.just(namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.FIND_ALL_BY_USER_WITH_GAME_NOT_COMPLETED,
                Map.of("user_id", userId,
                        "game_type", game.name()),
                new PuzzleItemRowMapper()));

    }

    /**
     * limit - минимальное кол-во (51) для того чтобы точно получить итемы из 3 разных пазлов
     * @param userId
     * @return
     */
    @Override
    public Mono<List<PuzzleItem>> findAllByUserNotUsed(Long userId) {
        return Mono.just(namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.FIND_ALL_BY_USER_NOT_COMPLETED,
                Map.of("user_id", userId),
                new PuzzleItemRowMapper()));
    }

    @Override
    public Mono<List<PuzzleItemWithSessionCreateDate>> findAllByUserCompleted(Long userId) {
        return Mono.just(namedParameterJdbcTemplate.query(PuzzleItemRepositorySql.FIND_ALL_BY_USER_COMPLETED,
                Map.of("user_id", userId, "session_state", List.of(SessionState.COMPLETED.name(), SessionState.EXPIRED.name())),
                new PuzzleItemWithSessionCreateDateRowMapper()));
    }

    @Override
    public Mono<Void> save(PuzzleItem puzzleItem) {
        return Mono.defer(() -> {
            namedParameterJdbcTemplate.update(PuzzleItemRepositorySql.SAVE,
                    Map.of("puzzle_item_id", puzzleItem.getPuzzleItemId(),
                            "puzzle_id", puzzleItem.getPuzzleId(),
                            "url", puzzleItem.getUrl()
                    ));
            return Mono.never();
        });
    }

    @Override
    public Mono<PuzzleItem> findById(String id) {
        return Mono.justOrEmpty(namedParameterJdbcTemplate.queryForObject(PuzzleItemRepositorySql.FIND_BY_ID,
                Map.of("puzzle_item_id", id),
                new PuzzleItemRowMapper()));
    }

}
