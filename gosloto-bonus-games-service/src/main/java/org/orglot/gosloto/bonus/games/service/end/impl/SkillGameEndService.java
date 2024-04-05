package org.orglot.gosloto.bonus.games.service.end.impl;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.end.BonusGameEndHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SkillGameEndService implements BonusGameEndHandler {

    private final UserSessionService userSessionService;
    private final LogRepository logRepository;
    private final BetDataService betDataService;
    private final PurchaseService purchaseService;

    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of(Game.SAPPER).contains(game);
    }

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            Integer prize = Objects.nonNull(isWin) && isWin ?
                    Integer.parseInt(betDataService.fromJsonBetData(userSession.getBet()).get(BetDataService.PRICE)) : 0;
            userSessionService.endUserSession(userSession.getUuid(), prize);
            userSession.setPrize(prize);
            if (prize > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile);
                if (!refill) {
                    return GameCompleteResult.error(GameCompleteResult.REFILL_ERROR);
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(),
                        null, prize, NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
        }
        return GameCompleteResult.builder().prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }
}
