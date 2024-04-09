package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.PuzzleItemInfo;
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

@Service
@RequiredArgsConstructor
public class InstantGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final PrizeService prizeService;
    private final BetDataService betDataService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
    private final PuzzleItemService puzzleItemService;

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

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        Reward reward = null;
        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            var prize = userSession.getPrize();
            if (Objects.isNull(prize)) {
                return GameCompleteResult.error(PRIZE_NULL);
            }

            reward = setReward(userSession);
            if (userSession.getPrize() > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile);
                if (!refill) {
                    return GameCompleteResult.error("refill error");
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(), null, userSession.getPrize(),
                        NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
            userSessionService.endUserSession(userSession.getUuid());
        }
        return GameCompleteResult.builder().reward(reward).prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }

    private Reward setReward(UserSession userSession) {
        var randomPuzzleItemNotUsed =
                puzzleItemService.getRandomNotUsed(userSession.getUserId(), Game.valueOf(userSession.getGameType()));
        if (Objects.isNull(randomPuzzleItemNotUsed)) {
            return null;
        }
        var reward = Reward.builder().puzzleItem(PuzzleItemInfo.builder()
                .puzzleItemId(randomPuzzleItemNotUsed.getPuzzleItemId())
                .url(randomPuzzleItemNotUsed.getUrl())
                .build()
        ).build();
        userSessionService.updatePuzzleItemId(userSession.getUuid(), randomPuzzleItemNotUsed.getPuzzleItemId());
        return reward;
    }
}
