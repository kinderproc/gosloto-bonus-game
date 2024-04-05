package org.orglot.gosloto.bonus.games.service.end.impl;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.end.BonusGameEndHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.PRIZE_NULL;

@Service
@RequiredArgsConstructor
public class InstantGameEndService implements BonusGameEndHandler {

    private final UserSessionService userSessionService;
    private final LogRepository logRepository;
    private final PurchaseService purchaseService;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.KUZMICH).contains(game);
    }

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            userSessionService.endUserSession(userSession.getUuid());
            var prize = userSession.getPrize();
            if (Objects.isNull(prize)) {
                return GameCompleteResult.error(PRIZE_NULL);
            }
            if (userSession.getPrize() > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile);
                if (!refill) {
                    return GameCompleteResult.error("refill error");
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(), null, userSession.getPrize(),
                        NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
        }
        return GameCompleteResult.builder().prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }
}
