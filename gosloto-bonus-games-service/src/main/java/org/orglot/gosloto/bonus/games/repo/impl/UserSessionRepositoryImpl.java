package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.impl.rowmapper.UserSessionRowMapper;
import org.orglot.gosloto.bonus.games.repo.impl.sql.UserSessionRepositorySql;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
        return Mono.fromCallable(() -> {
            var list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_SESSION_STATE_AND_GAME_TYPE,
                    Map.of("user_id", userId, "game_type", gameType, "session_state", sessionState),
                    new UserSessionRowMapper());
            return list.size() > 0 ? list.get(0) : null;
        });
    }

    @Override
    public Mono<UserSession> findByUserIdAndGameTypeAndSessionStateNot(long userId,
                                                                       @NonNull String gameType,
                                                                       @NonNull List<String> sessionStates) {
        return Mono.fromCallable(() -> {
            var list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_USER_ID_AND_SESSION_STATE_NOT_AND_GAME_TYPE,
                    Map.of("user_id", userId, "game_type", gameType, "session_states", sessionStates),
                    new UserSessionRowMapper());
            return list.size() > 0 ? list.get(0) : null;
        });
    }

    @Override
    public Mono<Boolean> updateSessionState(UUID uuid, @NonNull SessionState sessionState) {
        return Mono.fromCallable(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_SESSION_STATE, Map.of("uuid", uuid,
                    "session_state", sessionState.name()));
            return result > 0;
        });
    }

    @Override
    public Mono<Boolean> updateLastPrize(UUID uuid, Integer lastPrize) {
        return Mono.fromCallable(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_LAST_PRIZE,
                    Map.of("uuid", uuid,
                            "last_prize", lastPrize));
            return result > 0;
        });
    }

    @Override
    public Mono<Boolean> updateSessionStateAndCompleteDate(UUID uuid, @NonNull SessionState sessionState) {
        return Mono.fromCallable(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_SESSION_STATE_AND_COMPLETE_DATE, Map.of(
                    "uuid", uuid,
                    "session_state", sessionState.name(),
                    "complete_date", new Date()));
            return result > 0;
        });
    }

    @Override
    public Mono<Boolean> updatePuzzleItem(UUID uuid, @NonNull Integer puzzleItemId) {
        return Mono.fromCallable(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.UPDATE_PUZZLE_ITEM_ID, Map.of("uuid", uuid,
                "puzzle_item_id", puzzleItemId));
            return result > 0;
        });
    }

    @Override
    public Mono<UUID> createUserSession(@NonNull UserSession us) {
        return Mono.fromCallable(() -> {
            Map<String, Object> map = new HashMap<>();
            map.put("uuid", us.getUuid());
            map.put("user_id", us.getUserId());
            map.put("game_type", us.getGameType());
            map.put("session_state", SessionState.START.name());
            map.put("puzzle_item_id", us.getPuzzleItemId());
            map.put("bet", us.getBet());
            map.put("invoice_id", us.getInvoiceId());
            map.put("sap_transaction_id", us.getSapTransactionId());
            map.put("prize", us.getPrize().toString());
            int res = namedJdbcTemplate.update(UserSessionRepositorySql.CREATE_USER_SESSION, map);
            return res == 1 ? us.getUuid() : null;
        });
    }

    @Override
    public Mono<UserSession> findByUUID(UUID sessionUUID) {
        return Mono.fromCallable(() -> {
            List<UserSession> list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_ID, Map.of("uuid", sessionUUID),
                    new UserSessionRowMapper());
            return list.size() > 0 ? list.get(0) : null;
        });
    }

    @Override
    public Mono<UserSession> findByUUIDAndUserId(UUID uuid, Long userId) {
        return Mono.fromCallable(() -> {
            List<UserSession> list = namedJdbcTemplate.query(UserSessionRepositorySql.FIND_BY_ID_AND_USER_ID,
                    Map.of("uuid", uuid, "user_id", userId),
                    new UserSessionRowMapper());
            return list.size() > 0 ? list.get(0) : null;
        });
    }

    @Override
    public Mono<Boolean> updatePrizeAndStateAndCompleteDateByUUID(UUID uuid, List<Integer> prize, @NonNull SessionState sessionState) {
        return Mono.fromCallable(() -> {
            var result = namedJdbcTemplate.update(UserSessionRepositorySql.END_USER_SESSION,
                    Map.of("session_state", sessionState.name(),
                            "prize", prize.toString(),
                            "uuid", uuid,
                            "complete_date", new Date()));
            return result > 0;
        });
    }

}
