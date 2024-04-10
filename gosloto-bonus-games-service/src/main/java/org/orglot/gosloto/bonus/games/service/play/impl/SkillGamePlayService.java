package org.orglot.gosloto.bonus.games.service.play.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.play.BonusGamePlayHandler;
import org.springframework.stereotype.Service;

import java.util.List;
import javax.validation.constraints.NotNull;

@Service
@RequiredArgsConstructor
public class SkillGamePlayService implements BonusGamePlayHandler {

    private final UserSessionService userSessionService;

    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of(Game.SAPPER).contains(game);
    }

    @Override
    public BonusGamePlayStatus play(@NonNull UserSession userSession) {
        if (userSession.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, userSession.getUuid());
        }
        userSessionService.updateState(userSession.getUuid(), SessionState.IN_PROGRESS);
        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, userSession.getUuid());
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

        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, uuid);
    }
}
