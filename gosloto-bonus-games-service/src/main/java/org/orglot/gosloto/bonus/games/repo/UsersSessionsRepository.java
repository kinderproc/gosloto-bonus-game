package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@Repository
public interface UsersSessionsRepository {

    Mono<UserSession> findByUserIdAndGameTypeAndSessionState(long userId,
                                                             @NonNull String gameType,
                                                             @NonNull String sessionState);

    Mono<UserSession> findByUserIdAndGameTypeAndSessionStateNot(long userId,
                                                                @NonNull String gameType,
                                                                @NonNull List<String> sessionStates);

    Mono<Boolean> updateSessionState(UUID uuid, @NonNull SessionState sessionState);

    Mono<UUID> createUserSession(UserSession userSession);

    Mono<UserSession> findByUUID(UUID uuid);

    Mono<UserSession> findByUUIDAndUserId(UUID uuid, Long userId);

    Mono<UserSession> findByUserIdAndPuzzleId(long userId, String puzzleItemId);

    Mono<UserSession> findByUserIdAndModeAndPrice(long userId, Integer mode, Integer price);

    Mono<Boolean> updatePrizeAndStateByUUID(UUID uuid, Integer prize, @NonNull SessionState sessionState);

    Mono<Boolean> updatePuzzleItem(UUID uuid, @NotNull String puzzleItemId);

}
