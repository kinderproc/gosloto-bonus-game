package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.DefaultBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;
import static org.orglot.gosloto.bonus.games.service.PrizeService.NO_WIN;

@Slf4j
@Service
public class InstantGameProcessService extends AbstractBonusGameProcessHandler {

    private final RewardService rewardService;
    private final BonusGameSettingsService bonusGameSettingsService;

    public InstantGameProcessService(UserSessionService userSessionService,
                                     LogRepository logRepository,
                                     RewardService rewardService,
                                     BonusGameSettingsService bonusGameSettingsService,
                                     DefaultBuyService defaultBuyService,
                                     GrpcGoslotoAccrualClient accrualClient,
                                     PaymentRulesService paymentRulesService,
                                     AppProperties appProperties) {
        super(userSessionService, defaultBuyService, accrualClient,
                paymentRulesService, appProperties, logRepository);
        this.rewardService = rewardService;
        this.bonusGameSettingsService = bonusGameSettingsService;
    }

    @Override
    protected BonusGameSettingsService getBonusGameSettingsService() {
        return bonusGameSettingsService;
    }

    @Override
    protected BonusGameSpecType getExpectedSpec() {
        return BonusGameSpecType.INSTANT;
    }

    @Override
    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
        if (isIntervalGame(gameBuy.getGameType())) {
            return handleIntervalBuy(gameBuy, bonusGameSettingsService);
        }
        return super.buyGame(gameBuy);
    }

    @Override
    protected Mono<GameCompleteResult> doCompleteBonusGame(@NonNull UserSession userSession,
                                                           Boolean isWin,
                                                           int score,
                                                           int avscore,
                                                           String mobile) {
        return Mono.just(userSession)
                .filter(session -> !List.of(SessionState.COMPLETED, SessionState.EXPIRED)
                        .contains(session.getSessionState()))
                .flatMap(session -> {
                    var prizeSum = userSession.getPrize().stream().mapToInt(Integer::intValue).sum();
                    var reward = rewardService.getAndApplyRewards(userSession, mobile);
                    return executeDebit(session, prizeSum, isWin != null ? isWin : prizeSum > 0, mobile)
                            .flatMap(debitResp -> userSessionService.endUserSession(session.getUuid())
                                    .doOnNext(endUserSession ->
                                            logRepository.log(new NewBonusGameSessionMessage(
                                                    session.getGameType(), null, prizeSum,
                                                    NewBonusGameSessionMessage.SessionState.COMPLETED
                                            ))
                                    )
                                    .flatMap(result -> reward.map(rewards -> {
                                        if (debitResp.getRewards() != null) {
                                            debitResp.getRewards().forEach(r -> { });
                                        }
                                        return GameCompleteResult.builder()
                                                .rewards(rewards)
                                                .totalPrize(prizeSum)
                                                .status(PlayStatusResponse.SUCCESS)
                                                .build();
                                    }))
                            )
                            .onErrorResume(error -> {
                                log.error("Error when completeBonusGame with prize: {}", error.getMessage());
                                return Mono.just(GameCompleteResult.error(REFILL_ERROR));
                            });
                })
                .switchIfEmpty(Mono.just(GameCompleteResult.builder()
                        .totalPrize(Objects.isNull(userSession.getPrize()) ? NO_WIN :
                                userSession.getPrize().stream().mapToInt(Integer::intValue).sum())
                        .status(PlayStatusResponse.SUCCESS)
                        .build())
                )
                .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
    }
}
