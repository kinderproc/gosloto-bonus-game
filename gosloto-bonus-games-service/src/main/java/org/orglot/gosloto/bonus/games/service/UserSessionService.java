package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSessionService {
    private final UsersSessionsRepository usersSessionsRepository;

    public UUID createUserSession(BonusGameBuy gameBuy, String puzzleItemId, Long scalePositionId) {
        UserSession userSession = new UserSession();
        userSession.setGameType(gameBuy.getGameType());
        userSession.setUserId(gameBuy.getUserId());
        userSession.setPuzzleItemId(puzzleItemId);
        userSession.setScalePositionId(scalePositionId);
        return usersSessionsRepository.createUserSession(userSession);
    }
}
