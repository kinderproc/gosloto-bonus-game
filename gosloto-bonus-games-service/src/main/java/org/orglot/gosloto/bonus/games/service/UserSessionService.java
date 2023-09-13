package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSessionService {
    private final UsersSessionsRepository usersSessionsRepository;

    public List<UserSession> findByUserIdAndGameType(@NonNull Long userId, @NonNull Game gameType) {
        return usersSessionsRepository.findByUserIdAndGameType(userId, gameType);
    }

    public UUID createUserSession(BonusGameBuy gameBuy) {
        return usersSessionsRepository.createUserSession(toUserSession(gameBuy));
    }

    private UserSession toUserSession(BonusGameBuy gameBuy) {
        UserSession us = new UserSession();
        us.setGameType(gameBuy.getGameType());
        us.setUserId(gameBuy.getUserId());
        us.setPuzzleItemId(gameBuy.getPuzzleItemId());
        return us;
    }
}
