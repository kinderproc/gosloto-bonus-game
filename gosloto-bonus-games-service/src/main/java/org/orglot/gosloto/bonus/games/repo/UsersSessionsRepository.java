package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UsersSessionsRepository {

  UserSession findByGameTypeAndSessionState(long userId,
                                            @NonNull Game gameType,
                                            @NonNull SessionState sessionState);

  void updateSessionState(UUID uuid, @NonNull SessionState sessionState);

  UUID createUserSession(UserSession userSession);

  long updateUserSessionTicket(UUID uuid, long ticketId);

  UserSession findByUUID(UUID uuid);

  UserSession findByUUIDAndUserId(UUID uuid, Long userId);

  UserSession findByUserIdAndPuzzleId(long userId, String puzzleItemId);

  UserSession findByUserIdAndModeAndPrice(long userId, Integer mode, Integer price);

  void endUserSession(UUID uuid, Integer prize);

}
