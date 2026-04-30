package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.AccrualRewardService;
import org.orglot.gosloto.bonus.games.service.BetJsonParser;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.ConsumablesService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.SessionGameBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;
import static org.orglot.gosloto.bonus.games.service.PrizeService.NO_WIN;

/**
 * Сервис для сессионных игр.
 * Данный тип игр сохраняет состояние сессии внутри json в поле user_sessions.bet (consumables - список испоьзованных ресурсов)
 */
@Slf4j
@Service
public class SessionGameProcessService extends AbstractBonusGameProcessHandler {

  private final RewardService rewardService;
  private final AccrualRewardService accrualRewardService;
  private final BonusGameSettingsService bonusGameSettingsService;
  private final BetJsonParser betJsonParser;
  private final ConsumablesService consumablesService;

  public SessionGameProcessService(UserSessionService userSessionService,
                                   LogRepository logRepository,
                                   RewardService rewardService,
                                   AccrualRewardService accrualRewardService,
                                   BonusGameSettingsService bonusGameSettingsService,
                                   SessionGameBuyService sessionGameBuyService,
                                   BetJsonParser betJsonParser,
                                   ConsumablesService consumablesService,
                                   GrpcGoslotoAccrualClient accrualClient,
                                   PaymentRulesService paymentRulesService,
                                   AppProperties appProperties) {
    super(userSessionService, sessionGameBuyService, accrualClient,
        paymentRulesService, appProperties, logRepository);
    this.rewardService = rewardService;
    this.accrualRewardService = accrualRewardService;
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.betJsonParser = betJsonParser;
    this.consumablesService = consumablesService;
  }

  @Override
  protected BonusGameSettingsService getBonusGameSettingsService() {
    return bonusGameSettingsService;
  }

  @Override
  protected BonusGameSpecType getExpectedSpec() {
    return BonusGameSpecType.SESSION;
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    if (isIntervalGame(gameBuy.getGameType())) {
      return handleIntervalBuy(gameBuy, bonusGameSettingsService);
    }
    if (gameBuy.getConsumableUUID() != null && gameBuy.getSessionUUID() == null) {
      return Mono.just(BonusGameBuyStatus.error("Session UUID required to buy consumable"));
    }
    return super.buyGame(gameBuy);
  }

    @Override
    protected Mono<GameCompleteResult> doCompleteBonusGame(@NonNull UserSession userSession,
                                                           Boolean isWin,
                                                           int score,
                                                           int avscore,
                                                           String mobile) {
        if (userSession.getSessionState() == SessionState.COMPLETED || userSession
                .getSessionState() == SessionState.EXPIRED) {
            int total = (userSession.getPrize() == null) ? NO_WIN : userSession.getPrize()
                    .stream().mapToInt(Integer::intValue).sum();
            return Mono.just(GameCompleteResult.builder().totalPrize(total)
                    .status(PlayStatusResponse.SUCCESS).build());
        }
        var prizeSum = (userSession.getPrize() == null) ? 0 : userSession.getPrize()
                .stream().mapToInt(Integer::intValue).sum();
        boolean win = isWin != null ? isWin : prizeSum > 0;
        return rewardService.getRewardRuleIds(userSession, win)
                .flatMap(rewardRuleIds -> accrualRewardService.getCollectedPuzzleItemIds(userSession.getUserId(), rewardRuleIds)
                        .flatMap(collectedPuzzleItemIdsBefore ->
                                executeDebit(userSession, prizeSum, win, mobile, rewardRuleIds)
                                        .flatMap(debitResp -> accrualRewardService
                                                .toRewards(userSession, prizeSum, debitResp.getRewards(), collectedPuzzleItemIdsBefore)
                                                .flatMap(rewards -> userSessionService.endUserSession(userSession.getUuid())
                                                        .doOnNext(endUserSession ->
                                                                logRepository.log(new NewBonusGameSessionMessage(
                                                                        userSession.getGameType(), null, prizeSum,
                                                                        NewBonusGameSessionMessage.SessionState.COMPLETED
                                                                ))
                                                        )
                                                        .map(result -> GameCompleteResult.builder()
                                                                .rewards(rewards.isEmpty() ? null : rewards)
                                                                .totalPrize(prizeSum)
                                                                .status(PlayStatusResponse.SUCCESS)
                                                                .build()))))
                )
                .onErrorResume(error -> {
                    log.error("Error when completeBonusGame with prize: {}", error.getMessage());
                    return Mono.just(GameCompleteResult.error(REFILL_ERROR));
                });
    }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    return super.play(session, modeNumber)
        .flatMap(status ->
            betJsonParser.parseConsumablesOrEmptyReactive(session.getBet())
                .flatMap(used -> consumablesService
                    .fillAllConsumables(status, session.getGameType(), used))
        );
  }
}
