package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.AccrualRewardService;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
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
public class PrizeGameProcessService extends AbstractBonusGameProcessHandler {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final PurchaseService purchaseService;
  private final RewardService rewardService;
  private final AccrualRewardService accrualRewardService;

  public PrizeGameProcessService(UserSessionService userSessionService,
                                 BonusGameSettingsService bonusGameSettingsService,
                                 PurchaseService purchaseService,
                                 LogRepository logRepository,
                                 RewardService rewardService,
                                 AccrualRewardService accrualRewardService,
                                 DefaultBuyService defaultBuyService,
                                 GrpcGoslotoAccrualClient accrualClient,
                                 PaymentRulesService paymentRulesService,
                                 AppProperties appProperties) {
    super(userSessionService, defaultBuyService, accrualClient,
        paymentRulesService, appProperties, logRepository);
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.purchaseService = purchaseService;
    this.rewardService = rewardService;
    this.accrualRewardService = accrualRewardService;
  }

  @Override
  protected BonusGameSettingsService getBonusGameSettingsService() {
    return bonusGameSettingsService;
  }

  @Override
  protected BonusGameSpecType getExpectedSpec() {
    return BonusGameSpecType.PRIZE;
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    if (isIntervalGame(gameBuy.getGameType())) {
      return handleIntervalBuy(gameBuy, bonusGameSettingsService);
    }
    return defaultBuyService.buyGame(gameBuy, gameBuy.getPrice().doubleValue(), false);
  }

  @Override
  protected Mono<GameCompleteResult> doCompleteBonusGame(UserSession userSession,
                                                         Boolean isWin,
                                                         int score,
                                                         int avscore,
                                                         String mobile) {
    return Mono.just(userSession)
        .filter(session -> !List.of(SessionState.COMPLETED, SessionState.EXPIRED)
            .contains(session.getSessionState()))
        .flatMap(session -> {
          if (Objects.isNull(isWin) && avscore == 0) {
            return Mono.just(GameCompleteResult.error("avscore is null"));
          }
          var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
          var price = BetDataService.getIntFromJsonString(bet.get(BetDataService.PRICE));
          return purchaseService.consumeAttempt(userSession.getUserId(), price)
              .filter(result -> result)
              .flatMap(result -> {
                int prizeSum = calculateTotalPrize(userSession, isWin, score, avscore);
                boolean win = isWin != null ? isWin : prizeSum > 0;
                return rewardService.getRewardRuleIds(userSession, win)
                    .flatMap(rewardRuleIds -> accrualRewardService
                        .getCollectedPuzzleItemIds(session.getUserId(), rewardRuleIds)
                        .flatMap(collectedPuzzleItemIdsBefore ->
                            executeDebit(session, prizeSum, win, mobile, rewardRuleIds)
                                .flatMap(debitResp -> accrualRewardService
                                    .toRewards(session, prizeSum,
                                        debitResp.getRewards(), collectedPuzzleItemIdsBefore)
                                    .flatMap(rewards -> {
                                      List<Integer> prizes;
                                      if (prizeSum > 0) {
                                        prizes = Objects.requireNonNullElse(userSession.getPrize(), List.of());
                                      } else {
                                        prizes = List.of(NO_WIN);
                                      }
                                      return userSessionService
                                          .endUserSession(session.getUuid(), prizes)
                                          .doOnNext(endUserSession ->
                                              logRepository.log(
                                                  new NewBonusGameSessionMessage(
                                                      session.getGameType(), null,
                                                      prizeSum,
                                                      NewBonusGameSessionMessage
                                                          .SessionState
                                                          .COMPLETED))
                                          )
                                          .map(r -> GameCompleteResult.builder()
                                              .rewards(rewards.isEmpty() ? null : rewards)
                                              .totalPrize(prizeSum)
                                              .status(PlayStatusResponse.SUCCESS)
                                              .build());
                                    }))))
                    .onErrorResume(error -> {
                      log.error("Error when completeBonusGame with prize: {}", error.getMessage());
                      return Mono.just(GameCompleteResult.error(REFILL_ERROR));
                    });
              })
              .defaultIfEmpty(GameCompleteResult.builder()
                  .totalPrize(userSession.getPrize() == null ? NO_WIN :
                      userSession.getPrize().stream().mapToInt(Integer::intValue).sum())
                  .status(PlayStatusResponse.ERROR)
                  .build());
        })
        .switchIfEmpty(Mono.just(GameCompleteResult.builder()
            .totalPrize(userSession.getPrize() == null ? NO_WIN :
                userSession.getPrize().stream().mapToInt(Integer::intValue).sum())
            .status(PlayStatusResponse.SUCCESS)
            .build())
        )
        .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
  }

  private int calculateTotalPrize(UserSession userSession, Boolean isWin, int score, int avscore) {
    var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
    var modes = bonusGameSettingsService.getModes(BonusGameType.valueOf(userSession.getGameType()));
    var price = BetDataService.getBetPrice(bet, modes);
    double prize = price;
    if (score != 0 || avscore != 0) {
      if (bonusGameSettingsService.hasScale(userSession.getGameType(), price)) {
        prize = (double) score / (double) avscore * prize;
      } else {
        prize = ((double) score / (double) avscore >= 1) ? prize : NO_WIN;
      }
    } else if (Objects.nonNull(isWin)) {
      prize = isWin ? prize : NO_WIN;
    } else {
      prize = NO_WIN;
    }
    return (int) prize;
  }
}
