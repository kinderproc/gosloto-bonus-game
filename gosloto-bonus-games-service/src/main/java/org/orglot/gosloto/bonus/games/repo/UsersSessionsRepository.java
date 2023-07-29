package org.orglot.gosloto.bonus.games.repo;

import lombok.NonNull;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UsersSessionsRepository {

  List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull String gameType);

  UserSession findBySessionState(long userId,
                                 @NonNull String gameType,
                                 @NonNull String sessionState);

  void updateSessionState(long id, @NonNull String sessionState);
}
