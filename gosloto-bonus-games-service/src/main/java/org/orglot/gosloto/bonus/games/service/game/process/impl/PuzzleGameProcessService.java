package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import javax.validation.constraints.NotNull;

@Service
@RequiredArgsConstructor
public class PuzzleGameProcessService implements BonusGameProcessHandler {

    private static final Integer FIRST_MODE = 1;

    private final UserSessionService userSessionService;
    private final ScalePositionService scalePositionService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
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

        return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, uuid);
    }

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            ScalePosition scalePosition = scalePositionService.findById(userSession.getScalePositionId());

            Integer prize = prizeService.getPrize(Game.valueOf(userSession.getGameType()), FIRST_MODE, scalePosition.getPrice());
            userSession.setPrize(prize);
            if (Objects.nonNull(prize) && prize > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile);
                if (!refill) {
                    return GameCompleteResult.error(GameCompleteResult.REFILL_ERROR);
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(), null, prize,
                        NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
            userSessionService.endUserSession(userSession.getUuid(), prize);
        }
        return GameCompleteResult.builder().prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }
}
