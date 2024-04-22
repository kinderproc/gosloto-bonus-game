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
import javax.validation.constraints.NotNull;

@Service
@RequiredArgsConstructor
public class SkillGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
    private final PuzzleItemService puzzleItemService;

    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of(Game.MINESWEEPER).contains(game);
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
        List<Reward> reward = null;

        if (!SessionState.COMPLETED.equals(userSession.getSessionState())) {
            Integer prize = getPrize(isWin, userSession);
            reward = getReward(userSession);

            if (prize > 0) {
                var refill = purchaseService.refillBonus(prize, userSession.getGameType(), mobile, userSession.getUuid());
                if (!refill) {
                    return GameCompleteResult.error(GameCompleteResult.REFILL_ERROR);
                }
                logRepository.log(new NewBonusGameSessionMessage(userSession.getGameType(),
                        null, prize, NewBonusGameSessionMessage.SessionState.COMPLETED));
            }
            userSessionService.endUserSession(userSession.getUuid(), prize);
        }
        return GameCompleteResult.builder().rewards(reward).prize(userSession.getPrize()).status(PlayStatusResponse.SUCCESS).build();
    }

    private Integer getPrize(Boolean isWin, UserSession userSession) {
        Integer prize = Objects.nonNull(isWin) && isWin ?
                Integer.parseInt(BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF)
                        .get(BetDataService.PRICE)) : PrizeService.NO_WIN;
        userSession.setPrize(prize);
        return prize;
    }

    private List<Reward> getReward(UserSession userSession) {
        var randomPuzzleItemNotUsed = puzzleItemService.getRandomNotUsed(userSession.getUserId());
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
