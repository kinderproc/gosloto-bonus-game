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
import org.orglot.gosloto.bonus.games.service.AccrualRewardService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.DefaultBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;

@Slf4j
@Service
public class InstantGameProcessService extends AbstractBonusGameProcessHandler {

  private final RewardService rewardService;
  private final AccrualRewardService accrualRewardService;
  private final BonusGameSettingsService bonusGameSettingsService;

  public InstantGameProcessService(UserSessionService userSessionService,
                                   LogRepository logRepository,
                                   RewardService rewardService,
                                   AccrualRewardService accrualRewardService,
                                   BonusGameSettingsService bonusGameSettingsService,
                                   DefaultBuyService defaultBuyService,
                                   GrpcGoslotoAccrualClient accrualClient,
                                   PaymentRulesService paymentRulesService,
                                   AppProperties appProperties) {
    super(userSessionService, defaultBuyService, accrualClient,
        paymentRulesService, appProperties, logRepository);
    this.rewardService = rewardService;
    this.accrualRewardService = accrualRewardService;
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
          int prizeSum = PrizeService.getPrizeSum(session.getPrize());
          boolean win = Optional.ofNullable(isWin).orElse(PrizeService.isRealWin(session.getPrize()));
          
          List<Integer> finalPrizes;
          if (win) {
            if (prizeSum == 0 && PrizeService.hasAnyWin(session.getPrize())) {
              finalPrizes = PrizeService.ZERO_WIN_PRIZE;
            } else if (prizeSum > 0) {
              finalPrizes = session.getPrize() != null ? session.getPrize() : List.of(prizeSum);
            } else {
              finalPrizes = PrizeService.LOSE_PRIZE;
            }
          } else {
            finalPrizes = PrizeService.LOSE_PRIZE;
          }
          
          return rewardService.getRewardRuleIds(userSession, win)
              .flatMap(rewardRuleIds -> accrualRewardService
                  .getCollectedPuzzleItemIds(session.getUserId(), rewardRuleIds)
                  .flatMap(collectedPuzzleItemIdsBefore ->
                      executeDebit(session, prizeSum, win, mobile, rewardRuleIds)
                          .flatMap(debitResp -> accrualRewardService
                              .toRewards(session, prizeSum, debitResp.getRewards(),
                                  collectedPuzzleItemIdsBefore)
                              .flatMap(rewards -> userSessionService.endUserSession(session.getUuid(), finalPrizes)
                                  .doOnNext(endUserSession ->
                                      logRepository.log(new NewBonusGameSessionMessage(
                                          session.getGameType(), null, prizeSum,
                                          NewBonusGameSessionMessage.SessionState.COMPLETED
                                      ))
                                  )
                                  .map(result -> GameCompleteResult.builder()
                                      .rewards(rewards.isEmpty() ? null : rewards)
                                      .totalPrize(prizeSum)
                                      .status(PlayStatusResponse.SUCCESS)
                                      .build())
                              ))))
              .onErrorResume(error -> {
                log.error("Error when completeBonusGame with prize: {}", error.getMessage(), error);
                return Mono.just(GameCompleteResult.error(REFILL_ERROR));
              });
        })
        .switchIfEmpty(Mono.just(GameCompleteResult.builder()
            .totalPrize(PrizeService.getPrizeSum(userSession.getPrize()))
            .status(PlayStatusResponse.SUCCESS)
            .build())
        )
        .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
  }
}
