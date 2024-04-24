package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.UserSessionRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.UserSessionRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.validation.constraints.NotNull;

@Slf4j
@Component
public class UserSessionRepositoryImpl implements UsersSessionsRepository {

    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public UserSessionRepositoryImpl(@Qualifier("bonusGamesNamedParameterJdbcTemplate") NamedParameterJdbcTemplate namedJdbcTemplate) {
        this.namedJdbcTemplate = namedJdbcTemplate;
    }

    @Override
    public Mono<UserSession> findByUserIdAndGameTypeAndSessionState(long userId,
                                                                    @NonNull String gameType,
                                                                    @NonNull String sessionState) {
        return Mono.defer(() -> {
            var list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_SESSION_STATE_AND_GAME_TYPE,
                    Map.of("user_id", userId, "game_type", gameType, "session_state", sessionState),
                    new UserSessionRowMapper());
            return list.size() == 1 ? Mono.just(list.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<UserSession> findByUserIdAndGameTypeAndSessionStateNot(long userId,
                                                                       @NonNull String gameType,
                                                                       @NonNull List<String> sessionStates) {
        return Mono.defer(() -> {
            var list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_SESSION_STATE_NOT_AND_GAME_TYPE,
                    Map.of("user_id", userId, "game_type", gameType, "session_states", sessionStates),
                    new UserSessionRowMapper());
            log.info("list: {}", list);
            return list.size() > 0 ? Mono.just(list.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<Boolean> updateSessionState(UUID uuid, @NotNull SessionState sessionState) {
        return Mono.defer(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_SESSION_STATE, Map.of("uuid", uuid,
                    "session_state", sessionState.name()));
            return Mono.just(result > 0);
        });
    }

    @Override
    public Mono<Boolean> updatePuzzleItem(UUID uuid, @NotNull String puzzleItemId) {
        return Mono.defer(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_PUZZLE_ITEM_ID, Map.of("uuid", uuid,
                "puzzle_item_id", puzzleItemId));
            return Mono.just(result > 0);
        });
    }

    @Override
    public Mono<UUID> createUserSession(UserSession us) {
        return Mono.defer(() -> {
            Map<String, Object> map = new HashMap<>();
            map.put("uuid", us.getUuid());
            map.put("user_id", us.getUserId());
            map.put("game_type", us.getGameType());
            map.put("session_state", SessionState.START.name());
            map.put("puzzle_item_id", us.getPuzzleItemId());
            map.put("scale_position_id", us.getScalePositionId());
            map.put("bet", us.getBet());
            map.put("invoice_id", us.getInvoiceId());
            map.put("sap_transaction_id", us.getSapTransactionId());
            map.put("prize", us.getPrize());
            int res = namedJdbcTemplate.update(UserSessionRepositorySql.CREATE_USER_SESSION, map);
            return res == 1 ? Mono.just(us.getUuid()) : Mono.empty();
        });
    }

    @Override
    public Mono<UserSession> findByUUID(UUID sessionUUID) {
        return Mono.defer(() -> {
            List<UserSession> list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_ID, Map.of("uuid", sessionUUID),
                    new UserSessionRowMapper());
            return list.size() > 0 ? Mono.just(list.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<UserSession> findByUUIDAndUserId(UUID uuid, Long userId) {
        return Mono.defer(() -> {
            List<UserSession> list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_ID_AND_USER_ID,
                    Map.of("uuid", uuid, "user_id", userId),
                    new UserSessionRowMapper());
            return list.size() > 0 ? Mono.just(list.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<UserSession> findByUserIdAndPuzzleId(long userId, String puzzleItemId) {
        return Mono.defer(() -> {

            List<UserSession> sessions = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_PUZZLE_ITEM_ID,
                    Map.of("user_id", userId, "puzzle_item_id", puzzleItemId),
                    new UserSessionRowMapper());
            return sessions.size() > 0 ? Mono.just(sessions.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<UserSession> findByUserIdAndModeAndPrice(long userId, Integer mode, Integer price) {
        return Mono.defer(() -> {
            List<UserSession> sessions = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_MODE_AND_PRICE,
                    Map.of("user_id", userId, "price", price, "mode", mode),
                    new UserSessionRowMapper());
            return sessions.size() > 0 ? Mono.just(sessions.get(0)) : Mono.empty();
        });
    }

    @Override
    public Mono<Boolean> updatePrizeAndStateByUUID(UUID uuid, Integer prize, SessionState sessionState) {
        return Mono.defer(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.END_USER_SESSION,
                    Map.of("session_state", sessionState.name(), "prize", prize, "uuid", uuid));
            return Mono.just(result > 0);
        });
    }

}
