package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.BingoStepGameBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
public class BingoStepGameProcessService extends AbstractBonusGameProcessHandler {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final LogRepository logRepository;
  private final RewardService rewardService;

  public BingoStepGameProcessService(UserSessionService userSessionService,
                                   BonusGameSettingsService bonusGameSettingsService,
                                   BingoStepGameBuyService bingoStepGameBuyService,
                                   LogRepository logRepository,
                                   RewardService rewardService,
                                   GrpcGoslotoAccrualClient accrualClient,
                                   PaymentRulesService paymentRulesService,
                                     AppProperties appProperties) {
    super(userSessionService, bingoStepGameBuyService, accrualClient, paymentRulesService, appProperties);
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.rewardService = rewardService;
    this.logRepository = logRepository;
  }

  @Override
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.BINGO_STEP.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    return super.buyGame(gameBuy);
  }

  @Override
  public Mono<GameCompleteResult> completeBonusGame(UserSession userSession, Boolean isWin, int score, int avscore, String mobile) {
    return null;
  }

}
