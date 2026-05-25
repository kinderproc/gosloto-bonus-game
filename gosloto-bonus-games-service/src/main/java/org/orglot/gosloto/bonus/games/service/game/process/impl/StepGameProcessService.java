package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.bonus.games.model.response.Reward;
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
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;

@Slf4j
@Service
public class StepGameProcessService extends AbstractBonusGameProcessHandler {
  
  private static final Integer FIRST_STEP = 1;
  private static final Integer SECOND_STEP = 2;
  
  private final PrizeService prizeService;
  private final RewardService rewardService;
  private final AccrualRewardService accrualRewardService;
  private final BonusGameSettingsService bonusGameSettingsService;
  
  public StepGameProcessService(UserSessionService userSessionService,
                                DefaultBuyService defaultBuyService,
                                PrizeService prizeService,
                                RewardService rewardService,
                                AccrualRewardService accrualRewardService,
                                LogRepository logRepository,
                                BonusGameSettingsService bonusGameSettingsService,
                                GrpcGoslotoAccrualClient accrualClient,
                                PaymentRulesService paymentRulesService,
                                AppProperties appProperties) {
    super(userSessionService, defaultBuyService, accrualClient,
        paymentRulesService, appProperties, logRepository);
    this.prizeService = prizeService;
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
    return BonusGameSpecType.STEP;
  }
  
  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    if (isIntervalGame(session.getGameType())) {
      return Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.IN_PROGRESS)
          .prizes(PrizeService.LOSE_PRIZE)
          .sessionUUID(session.getUuid())
          .build());
    }
    return switch (session.getSessionState()) {
      case COMPLETED -> Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.SUCCESS)
          .prizes(session.getPrize() != null ? session.getPrize() : PrizeService.LOSE_PRIZE)
          .sessionUUID(session.getUuid())
          .build());
      case EXPIRED -> Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.ERROR)
          .prizes(PrizeService.LOSE_PRIZE)
          .sessionUUID(session.getUuid())
          .build());
      case START -> firstPlay(session, modeNumber);
      default -> this.playInternal(session, modeNumber);
    };
  }
  
  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    if (isIntervalGame(gameBuy.getGameType())) {
      return handleIntervalBuy(gameBuy, bonusGameSettingsService);
    }
    return super.buyGame(gameBuy);
  }
  
  private Mono<BonusGamePlayStatus> firstPlay(@NonNull UserSession session, Integer modeNumber) {
    if (!List.of(FIRST_STEP, SECOND_STEP).contains(modeNumber)) {
      return Mono.just(BonusGamePlayStatus.error("firstPlay error, sessionUUID " +
          session.getUuid() + " mode number " + modeNumber));
    }
    return userSessionService.playUserSession(session.getUuid())
        .flatMap(v -> playInternal(session, modeNumber));
  }
  
  private Mono<BonusGamePlayStatus> playInternal(@NonNull UserSession session, Integer modeNumber) {
    if (isIntervalGame(session.getGameType())) {
      return Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.IN_PROGRESS)
          .prizes(PrizeService.LOSE_PRIZE)
          .sessionUUID(session.getUuid())
          .build());
    }
    if (FIRST_STEP.equals(modeNumber)) {
      List<Integer> prizes = session.getPrize() != null ? session.getPrize() : PrizeService.LOSE_PRIZE;
      return Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.IN_PROGRESS)
          .prizes(prizes)
          .sessionUUID(session.getUuid())
          .build());
    }
    int lastPrize = calculateLastPrize(modeNumber, session);
    if (lastPrize == 0) {
      boolean hasZeroWin = PrizeService.isZeroWin(session.getPrize());
      List<Integer> prizes = hasZeroWin ? PrizeService.ZERO_WIN_PRIZE : PrizeService.LOSE_PRIZE;
      return Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.IN_PROGRESS)
          .prizes(prizes)
          .sessionUUID(session.getUuid())
          .build());
    }
    var randomIds = prizeService.getRandomIds(BonusGameType.valueOf(session.getGameType()),
        modeNumber, lastPrize, true);
    return rewardService.getRandomRewardsByRandomIds(randomIds)
        .collectList()
        .flatMap(rewards -> {
          List<Integer> prizes = rewards.stream().map(reward -> reward.getValue().intValue()).toList();
          int totalPrize = (int) rewards.stream()
              .mapToLong(Reward::getValue)
              .sum();
          return userSessionService.playUserSession(session.getUuid(), totalPrize)
              .thenReturn(BonusGamePlayStatus.builder()
                  .status(PlayStatusResponse.IN_PROGRESS)
                  .prizes(prizes)
                  .sessionUUID(session.getUuid())
                  .build());
        });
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
          int prizeSum = userSession.getLastPrize() != null ? userSession.getLastPrize() : PrizeService.getPrizeSum(userSession.getPrize());
          boolean win = isWin != null ? isWin : prizeSum > 0;
          
          List<Integer> finalPrizes;
          if (win) {
            if (prizeSum == 0) {
              finalPrizes = PrizeService.ZERO_WIN_PRIZE;
            } else {
              finalPrizes = List.of(prizeSum);
            }
          } else {
            finalPrizes = PrizeService.LOSE_PRIZE;
          }
          
          return rewardService.getRewardRuleIds(userSession, win)
              .flatMap(rewardRuleIds ->
                  accrualRewardService.getCollectedPuzzleItemIds(session.getUserId(), rewardRuleIds)
                      .flatMap(collectedPuzzleItemIdsBefore ->
                          executeDebit(session, prizeSum, win, mobile, rewardRuleIds)
                              .flatMap(debitResp -> accrualRewardService
                                  .toRewards(session, prizeSum, debitResp.getRewards(),
                                      collectedPuzzleItemIdsBefore)
                                  .flatMap(rewards -> userSessionService
                                      .endUserSession(session.getUuid(), finalPrizes)
                                      .doOnNext(endUserSession -> logRepository.log(
                                          new NewBonusGameSessionMessage(
                                              session.getGameType(), null, prizeSum,
                                              NewBonusGameSessionMessage.SessionState.COMPLETED)))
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
            .totalPrize(PrizeService.getPrizeSum(userSession.getPrize()))
            .status(PlayStatusResponse.SUCCESS)
            .build())
        )
        .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
  }
  
  private int calculateLastPrize(Integer modeNumber, UserSession session) {
    if (SECOND_STEP.equals(modeNumber)) {
      return session.getPrize() == null ? PrizeService.NO_WIN :
          session.getPrize().stream().mapToInt(Integer::intValue).sum();
    } else if (modeNumber > SECOND_STEP) {
      if (Objects.nonNull(session.getLastPrize())) {
        return session.getLastPrize();
      }
      log.warn("For more then second step on play last prize is null, user session {}, modeNumber {}",
          session, modeNumber);
      return PrizeService.NO_WIN;
    } else {
      log.warn("For status PLAYING error modeNumber, user session {}, modeNumber {}", session, modeNumber);
      return PrizeService.NO_WIN;
    }
  }
}
