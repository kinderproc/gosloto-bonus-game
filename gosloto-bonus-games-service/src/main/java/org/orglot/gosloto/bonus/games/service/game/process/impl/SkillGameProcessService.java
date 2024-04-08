package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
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

@Service
@RequiredArgsConstructor
public class SkillGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
    private final BetDataService betDataService;
    private final PurchaseService purchaseService;
    private final PuzzleItemService puzzleItemService;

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
            return new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, uuid);
        }

        return new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, uuid);
    }

    @Override
    public GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        Reward reward = null;

        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            Integer prize = Objects.nonNull(isWin) && isWin ?
                    Integer.parseInt(betDataService.fromJsonBetData(userSession.getBet()).get(BetDataService.PRICE)) : 0;
            userSession.setPrize(prize);
            Integer prize = setPrize(isWin, userSession);
            reward = setReward(userSession);

            if (prize > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile);
                if (!refill) {
                    return GameCompleteResult.error(GameCompleteResult.REFILL_ERROR);
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(),
                        null, prize, NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
            userSessionService.endUserSession(userSession.getUuid(), prize);
        }
        return GameCompleteResult.builder().reward(reward).prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }

    private Integer setPrize(Boolean isWin, UserSession userSession) {
        Integer prize = Objects.nonNull(isWin) && isWin ?
                Integer.parseInt(betDataService.fromJsonBetData(userSession.getBet()).get(BetDataService.PRICE)) : PrizeService.NO_WIN;
        userSession.setPrize(prize);
        return prize;
    }

    private Reward setReward(UserSession userSession) {
        var randomPuzzleItemNotUsed =
                puzzleItemService.getRandomNotUsed(userSession.getUserId(), Game.valueOf(userSession.getGameType()));
        var reward = Reward.builder().puzzleItem(PuzzleItemInfo.builder()
                .puzzleItemId(randomPuzzleItemNotUsed.getPuzzleItemId())
                .url(randomPuzzleItemNotUsed.getUrl())
                .build()
        ).build();
        userSessionService.updatePuzzleItemId(userSession.getUuid(), randomPuzzleItemNotUsed.getPuzzleItemId());
        return reward;
    }
}
