package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UsersSessionsRepository {

  List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull Game gameType);

  UserSession findByGameTypeAndSessionState(long userId,
                                            @NonNull Game gameType,
                                            @NonNull SessionState sessionState);

  void updateSessionState(UUID uuid, @NonNull SessionState sessionState);

  public UUID createUserSession(UserSession userSession);

  public long updateUserSessionTicket(UUID uuid, long ticketId);

  UserSession findByUUID(UUID uuid);

  List<UserSession> findBySessionState(Long userId, SessionState sessionState);

  UserSession findByUserIdAndPuzzleItemId(long userId, String puzzleItemId);

  void endUserSession(UUID uuid, Integer prize);

}
