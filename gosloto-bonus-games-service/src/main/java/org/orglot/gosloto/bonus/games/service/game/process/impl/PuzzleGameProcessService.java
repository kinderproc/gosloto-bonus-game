package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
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

/**
 * Сервис для поддержки старой логики
 */
@Slf4j
@Service
@Deprecated
@RequiredArgsConstructor
public class PuzzleGameProcessService implements BonusGameProcessHandler {

    private final UserSessionService userSessionService;
    private final ScalePositionService scalePositionService;
    private final PurchaseService purchaseService;
    private final LogRepository logRepository;

    /**
     * Пока все старые игры перенесены на новую логику, но этот сервис пока не удаляю, удалится после успешного релиза
     */
    @Override
    public boolean supportedGame(@NotNull Game game) {
        return List.of().contains(game);
    }

    @Override
    public Mono<GameCompleteResult> completeBonusGame(@NotNull UserSession userSession, Boolean isWin, String mobile) {
            return Mono.just(userSession)
                    .filter(session -> !SessionState.COMPLETED.equals(session.getSessionState()))
                    .flatMap(session -> {
                            var prize = session.getPrize();
                            if (Objects.nonNull(prize) && prize > 0) {
                                return Mono.fromCallable(() ->
                                                purchaseService.refillBonus(prize, session.getGameType(), mobile, userSession.getUuid()))
                                        .filter(refillSuccess -> refillSuccess)
                                        .flatMap(refillSuccess -> userSessionService.endUserSession(session.getUuid(), prize))
                                        .doOnNext(endUserSession ->
                                                logRepository.log(new NewBonusGameSessionMessage(session.getGameType(), null, prize,
                                                        NewBonusGameSessionMessage.SessionState.COMPLETED
                                                ))
                                        )
                                        .thenReturn(GameCompleteResult.builder().prize(prize).status(PlayStatusResponse.SUCCESS).build())
                                        .switchIfEmpty(Mono.just(GameCompleteResult.error(REFILL_ERROR)))
                                        .doOnError(error -> log.error("Error when completeBonusGame with prize: {}", error.getMessage()));
                            } else {
                                return userSessionService.endUserSession(session.getUuid(), prize)
                                        .doOnNext(endUserSession ->
                                                logRepository.log(new NewBonusGameSessionMessage(
                                                        session.getGameType(), null, prize,
                                                        NewBonusGameSessionMessage.SessionState.COMPLETED
                                                ))
                                        )
                                        .thenReturn(GameCompleteResult.builder().prize(prize).status(PlayStatusResponse.SUCCESS).build());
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
