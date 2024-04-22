package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.jetbrains.annotations.NotNull;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UsersSessionsRepository {

  UserSession findByUserIdAndGameTypeAndSessionState(long userId,
                                                     @NonNull String gameType,
                                                     @NonNull String sessionState);

  UserSession findByUserIdAndGameTypeAndSessionStateNot(long userId,
                                                        @NonNull String gameType,
                                                        @NonNull List<String> sessionStates);

  Boolean updateSessionState(UUID uuid, @NonNull SessionState sessionState);

  Boolean updatePuzzleItem(UUID uuid, @NotNull String puzzleItemId);

  UUID createUserSession(UserSession userSession);

  long updateUserSessionTicket(UUID uuid, long ticketId);

  UserSession findByUUID(UUID uuid);

  UserSession findByUUIDAndUserId(UUID uuid, Long userId);

  UserSession findByUserIdAndPuzzleId(long userId, String puzzleItemId);

  UserSession findByUserIdAndModeAndPrice(long userId, Integer mode, Integer price);

  Boolean updatePrizeAndStateByUUID(UUID uuid, Integer prize, @NonNull SessionState sessionState);

}
