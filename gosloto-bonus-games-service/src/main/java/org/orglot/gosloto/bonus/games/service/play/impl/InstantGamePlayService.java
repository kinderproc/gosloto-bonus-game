package org.orglot.gosloto.bonus.games.service.play.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.play.BonusGamePlayHandler;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InstantGamePlayService implements BonusGamePlayHandler {

    private final UserSessionService userSessionService;
    private final PrizeService prizeService;
    private final BetDataService betDataService;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.KUZMICH).contains(game);
    }

    @Override
    public BonusGamePlayStatus play(UserSession userSession) {
        if (userSession.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, userSession.getUuid());
        }
        var bet = betDataService.fromJsonBetData(userSession.getBet());
        var prize = prizeService.getPrize(Game.valueOf(userSession.getGameType()), Integer.parseInt(bet.get(BetDataService.MODE)),
                Integer.parseInt(bet.get(BetDataService.PRICE)));
        userSessionService.playUserSession(userSession.getUuid(), prize);
        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, prize, userSession.getUuid());
    }

    @Override
    public BonusGamePlayStatus playStatus(@NonNull UserSession session) {
        var uuid = session.getUuid();
        if (SessionState.EXPIRED.equals(session.getSessionState())) {
            return new BonusGamePlayStatus(PlayStatusResponse.ERROR, "request expired");
        }
        if (SessionState.IN_PROGRESS.equals(session.getSessionState())) {
            return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, uuid);
        }
        if (SessionState.COMPLETED.equals(session.getSessionState())) {
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, uuid);
        }

        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, session.getPrize(), uuid);
    }
}
