package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.PuzzleItemService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.PRIZE_NULL;
import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;

@Service
@RequiredArgsConstructor
public class InstantGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final PrizeService prizeService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
    private final PuzzleItemService puzzleItemService;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.SUPERKUZMICH).contains(game);
    }

    @Override
    public BonusGamePlayStatus play(UserSession userSession) {
        if (userSession.getSessionState() == SessionState.COMPLETED) {
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, userSession.getUuid());
        }
        var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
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

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        List<Reward> reward = null;
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            var prize = userSession.getPrize();
            if (Objects.isNull(prize)) {
                return GameCompleteResult.error(PRIZE_NULL);
            }

            reward = getReward(userSession);
            if (userSession.getPrize() > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile, userSession.getUuid());
                if (!refill) {
                    return GameCompleteResult.error(REFILL_ERROR);
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(), null, userSession.getPrize(),
                        NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
            userSessionService.endUserSession(userSession.getUuid());
        }
        return GameCompleteResult.builder().rewards(reward).prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }

    private List<Reward> getReward(UserSession userSession) {
        var randomPuzzleItemNotUsed =
                puzzleItemService.getRandomNotUsed(userSession.getUserId());
        if (Objects.isNull(randomPuzzleItemNotUsed)) {
            return null;
        }
        var reward = Reward.builder()
                .url(randomPuzzleItemNotUsed.getUrl())
                .id(randomPuzzleItemNotUsed.getPuzzleItemId())
                .value(null)
                .build();
        userSessionService.updatePuzzleItemId(userSession.getUuid(), randomPuzzleItemNotUsed.getPuzzleItemId());
        return List.of(reward);
    }
}
