package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UsersSessionsRepository {

  List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull Game gameType);

  UserSession findBySessionState(long userId,
                                 @NonNull Game gameType,
                                 @NonNull SessionState sessionState);

  void updateSessionState(long id, @NonNull SessionState sessionState);

  public long createUserSession(UserSession userSession);

  public long updateUserSessionTicket(long sessionId, long ticketId);

  UserSession findById(long sessionId);

}
