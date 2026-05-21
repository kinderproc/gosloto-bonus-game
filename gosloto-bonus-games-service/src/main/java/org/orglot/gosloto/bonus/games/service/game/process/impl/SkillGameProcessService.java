package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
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
public class SkillGameProcessService extends AbstractBonusGameProcessHandler {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final RewardService rewardService;
  private final AccrualRewardService accrualRewardService;

  public SkillGameProcessService(UserSessionService userSessionService,
                                 DefaultBuyService defaultBuyService,
                                 BonusGameSettingsService bonusGameSettingsService,
                                 LogRepository logRepository,
                                 RewardService rewardService,
                                 AccrualRewardService accrualRewardService,
                                 GrpcGoslotoAccrualClient accrualClient,
                                 PaymentRulesService paymentRulesService,
                                 AppProperties appProperties) {
    super(userSessionService, defaultBuyService, accrualClient,
        paymentRulesService, appProperties, logRepository);
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.rewardService = rewardService;
    this.accrualRewardService = accrualRewardService;
  }

  @Override
  protected BonusGameSettingsService getBonusGameSettingsService() {
    return bonusGameSettingsService;
  }

  @Override
  protected BonusGameSpecType getExpectedSpec() {
    return BonusGameSpecType.SKILL;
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
                    if (Objects.isNull(isWin) && avscore == 0) {
                        return Mono.just(GameCompleteResult.error("score or avscore is null"));
                    }
                    int prizeSum = calculateTotalPrize(userSession, isWin, score, avscore);
                    boolean win = isWin != null ? isWin : prizeSum > 0;
                    return rewardService.getRewardRuleIds(userSession, win)
                            .flatMap(rewardRuleIds -> accrualRewardService
                                    .getCollectedPuzzleItemIds(session.getUserId(), rewardRuleIds)
                                    .flatMap(collectedPuzzleItemIdsBefore ->
                                            executeDebit(session, prizeSum, win, mobile, rewardRuleIds)
                                                    .flatMap(debitResp -> accrualRewardService
                                                            .toRewards(session, prizeSum, debitResp.getRewards(),
                                                                    collectedPuzzleItemIdsBefore)
                                                            .flatMap(rewards -> userSessionService.endUserSession(session.getUuid(),
                                                                            prizeSum > 0 ?
                                                                                Objects.requireNonNullElseGet(
                                                                                    userSession.getPrize(), List::of) :
                                                                                List.of(NO_WIN))
                                                                    .doOnNext(endUserSession ->
                                                                            logRepository.log(new NewBonusGameSessionMessage(
                                                                                    session.getGameType(), null, prizeSum,
                                                                                    NewBonusGameSessionMessage.SessionState.COMPLETED))
                                                                    )
                                                                    .map(result -> GameCompleteResult.builder()
                                                                            .rewards(rewards.isEmpty() ? null : rewards)
                                                                            .totalPrize(prizeSum)
                                                                            .status(PlayStatusResponse.SUCCESS)
                                                                            .build())))))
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

  private Integer calculateTotalPrize(UserSession userSession, Boolean isWin, int score, int avscore) {
    var bet = BetDataService.fromJsonBetData(userSession.getBet(), BetDataService.BET_DATA_TYPE_REF);
    var modes = bonusGameSettingsService.getModes(BonusGameType.valueOf(userSession.getGameType()));
    var price = BetDataService.getBetPrice(bet, modes);
    double prize = price;
    if (score != 0 || avscore != 0) {
      var scoreResult = (double) score / (double) avscore;
      var validatedScoreResult = scoreResult > 1 ? 1 : scoreResult;
      if (bonusGameSettingsService.hasScale(userSession.getGameType(), price)) {
        prize = validatedScoreResult * prize;
      } else {
        prize = validatedScoreResult == 1 ? prize : NO_WIN;
      }
    } else if (Objects.nonNull(isWin)) {
      prize = isWin ? prize : NO_WIN;
    } else {
      prize = NO_WIN;
    }
    return (int) prize;
  }
}
