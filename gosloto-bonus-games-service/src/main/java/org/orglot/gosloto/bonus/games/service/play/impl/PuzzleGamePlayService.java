package org.orglot.gosloto.bonus.games.service.play.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.play.BonusGamePlayHandler;
import org.springframework.stereotype.Service;

import java.util.List;
import javax.validation.constraints.NotNull;

@Service
@RequiredArgsConstructor
public class PuzzleGamePlayService implements BonusGamePlayHandler {

    private final UserSessionService userSessionService;
    private final ScalePositionService scalePositionService;
    private final BetDataService betDataService;
    private final PrizeService prizeService;

    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of(Game.LUCKY_CHARGE, Game.SWEETS_CARNIVAL).contains(game);
    }

    @Override
    public BonusGamePlayStatus play(UserSession userSession) {
        if (userSession.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, userSession.getUuid());
        }
        userSessionService.updateState(userSession.getUuid(), SessionState.IN_PROGRESS);
        ScalePosition scalePosition = scalePositionService.findById(userSession.getScalePositionId());
        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, userSession.getUuid(), scalePosition.getScale());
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
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, session.getPrize(), uuid);
        }

        var bet = betDataService.fromBetData(session.getBet());
        var prize = prizeService.getPrize(Game.valueOf(session.getGameType()), Integer.valueOf(bet.get("mode")));
        return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, prize, uuid);
    }
}
