package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.PRIZE_NULL;
import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstantGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;
    private final RewardService rewardService;

    @Override
    public boolean supportedGame(Game game) {
        return List.of(Game.SUPERKUZMICH, Game.LUCKY_CHARGE, Game.SWEETS_CARNIVAL).contains(game);
    }

    @Override
    public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, String mobile) {
        return Mono.just(userSession)
                .filter(session -> !SessionState.COMPLETED.equals(session.getSessionState()))
                .flatMap(session -> {
                    Integer prize = session.getPrize();
                    var reward = rewardService.getAndApplyRewards(userSession, mobile);

                    if (Objects.isNull(prize)) {
                        return Mono.just(GameCompleteResult.error(PRIZE_NULL));
                    }

                    if (prize > 0) {
                        return Mono.fromCallable(() ->
                                        purchaseService.refillBonus(prize, session.getGameType(), mobile, userSession.getUuid()))
                                .filter(refillSuccess -> refillSuccess)
                                .flatMap(refillSuccess -> userSessionService.endUserSession(session.getUuid()))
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
                        return userSessionService.endUserSession(session.getUuid())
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

}
