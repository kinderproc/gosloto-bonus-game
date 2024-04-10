package org.orglot.gosloto.bonus.games.service.end.impl;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.end.BonusGameEndHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;

import java.util.List;
import javax.validation.constraints.NotNull;

@Service
@RequiredArgsConstructor
public class PuzzleGameEndService implements BonusGameEndHandler {

    private final UserSessionService userSessionService;
    private final LogRepository logRepository;

    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of(Game.LUCKY_CHARGE, Game.SWEETS_CARNIVAL).contains(game);
    }

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin) {
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            Integer prize = 0;
            userSessionService.endUserSession(userSession.getUuid(), prize);
            userSession.setPrize(prize);
            if (prize > 0) {
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(),
                        null, prize, NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
        }
        return GameCompleteResult.builder().prize(userSession.getPrize()).build();
    }
}
