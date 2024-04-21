package org.orglot.gosloto.bonus.games.service.game.process.impl;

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
import reactor.core.publisher.Mono;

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
    public Mono<BonusGamePlayStatus> play(UserSession session) {
        return Mono.just(session).flatMap(userSession -> {
            if (userSession.getSessionState() == SessionState.COMPLETED) {
                return Mono.just(new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, userSession.getUuid()));
            } else {
                return userSessionService.updateState(userSession.getUuid(), SessionState.IN_PROGRESS)
                        .thenReturn(new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, userSession.getUuid()));
            }
        });
    }

    @Override
    public Mono<BonusGamePlayStatus> playStatus(UserSession userSession) {
        return Mono.just(userSession).flatMap(session -> {
            if (SessionState.EXPIRED.equals(session.getSessionState())) {
                return Mono.just(new BonusGamePlayStatus(PlayStatusResponse.ERROR, "request expired"));
            }
            PlayStatusResponse status = SessionState.COMPLETED.equals(session.getSessionState()) ? PlayStatusResponse.SUCCESS :
                    PlayStatusResponse.IN_PROGRESS;

            return Mono.just(new BonusGamePlayStatus(status, session.getUuid()));
        });
    }

    @Override
    public Mono<GameCompleteResult> completeBonusGame(UserSession userSession, Boolean isWin, String mobile) {
        return Mono.just(userSession)
                .filter(session -> !SessionState.COMPLETED.equals(session.getSessionState()))
                .flatMap(session -> {
                    int prize = getPrize(isWin, userSession);
                    reward = getReward(userSession);
                    if (prize > 0) {
                        return Mono.just(purchaseService.refillBonus(prize, session.getGameType(), mobile))
                                .filter(refillSuccess -> refillSuccess)
                                .flatMap(refillSuccess -> userSessionService.endUserSession(session.getUuid(), prize))
                                .doOnNext(endUserSession ->
                                        logRepository.log(new NewBonusGameSessionMessage(
                                                session.getGameType(), null, prize,
                                                NewBonusGameSessionMessage.SessionState.COMPLETED
                                        ))
                                )
                                .switchIfEmpty(GameCompleteResult.error(GameCompleteResult.REFILL_ERROR))
                                .thenReturn(GameCompleteResult.builder().prize(prize).rewards(reward).status(PlayStatusResponse.SUCCESS).build());
                    } else {
                        return userSessionService.endUserSession(session.getUuid(), prize)
                                .doOnNext(endUserSession ->
                                        logRepository.log(new NewBonusGameSessionMessage(session.getGameType(), null, prize,
                                                NewBonusGameSessionMessage.SessionState.COMPLETED
                                        ))
                                )
                                .thenReturn(GameCompleteResult.builder().prize(prize).rewards(reward).status(PlayStatusResponse.SUCCESS).build());
                    }
                })
                .switchIfEmpty(Mono.just(GameCompleteResult.builder()
                        .prize(userSession.getPrize())
                        .status(PlayStatusResponse.SUCCESS)
                        .build())
                );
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
