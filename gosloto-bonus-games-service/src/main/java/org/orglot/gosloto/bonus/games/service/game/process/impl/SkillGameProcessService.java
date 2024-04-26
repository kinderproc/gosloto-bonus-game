package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;

@Slf4j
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
    public Mono<BonusGamePlayStatus> play(@NonNull UserSession session) {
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
    public Mono<BonusGamePlayStatus> playStatus(@NonNull UserSession userSession) {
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
    public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, String mobile) {
        return Mono.just(userSession)
                .filter(session -> !SessionState.COMPLETED.equals(session.getSessionState()))
                .flatMap(session -> {
                    int prize = getPrize(isWin, userSession);
                    var reward = getReward(userSession);
                    if (prize > 0) {
                        return Mono.fromCallable(() ->
                                        purchaseService.refillBonus(prize, session.getGameType(), mobile, userSession.getUuid()))
                                .filter(refillSuccess -> refillSuccess)
                                .flatMap(refillSuccess -> userSessionService.endUserSession(session.getUuid(), prize))
                                .doOnNext(endUserSession ->
                                        logRepository.log(new NewBonusGameSessionMessage(
                                                session.getGameType(), null, prize,
                                                NewBonusGameSessionMessage.SessionState.COMPLETED
                                        ))
                                )
                                .flatMap(result -> reward.map(rewards -> GameCompleteResult.builder()
                                        .rewards(rewards)
                                        .prize(prize)
                                        .status(PlayStatusResponse.SUCCESS)
                                        .build()))
                                .switchIfEmpty(Mono.just(GameCompleteResult.error(REFILL_ERROR)))
                                .doOnError(error -> log.error("Error when completeBonusGame with prize: {}", error.getMessage()));
                    } else {
                        return userSessionService.endUserSession(session.getUuid(), prize)
                                .doOnNext(endUserSession ->
                                        logRepository.log(new NewBonusGameSessionMessage(session.getGameType(), null, prize,
                                                NewBonusGameSessionMessage.SessionState.COMPLETED
                                        ))
                                )
                                .flatMap(result -> reward.map(rewards -> GameCompleteResult.builder()
                                        .rewards(rewards)
                                        .prize(prize)
                                        .status(PlayStatusResponse.SUCCESS)
                                        .build()));
                    }
                })
                .switchIfEmpty(Mono.just(GameCompleteResult.builder()
                        .prize(userSession.getPrize())
                        .status(PlayStatusResponse.SUCCESS)
                        .build())
                )
                .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
    }

    private Integer getPrize(Boolean isWin, UserSession userSession) {
        Integer prize = Objects.nonNull(isWin) && isWin ?
                Integer.parseInt(BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF)
                        .get(BetDataService.PRICE)) : PrizeService.NO_WIN;
        userSession.setPrize(prize);
        return prize;
    }

    private Mono<List<Reward>> getReward(UserSession userSession) {
        return puzzleItemService.getRandomNotUsed(userSession.getUserId())
                .flatMap(randomPuzzleItemNotUsed -> {
                    var reward = Reward.builder()
                            .url(randomPuzzleItemNotUsed.getUrl())
                            .id(randomPuzzleItemNotUsed.getPuzzleItemId())
                            .build();
                    return userSessionService.updatePuzzleItemId(userSession.getUuid(), randomPuzzleItemNotUsed.getPuzzleItemId())
                            .map(result -> List.of(reward));
                });
    }
}
