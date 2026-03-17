package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.BingoStepGameBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
public class BingoStepGameProcessService extends AbstractBonusGameProcessHandler {

    private final BonusGameSettingsService bonusGameSettingsService;

    public BingoStepGameProcessService(UserSessionService userSessionService,
                                       BonusGameSettingsService bonusGameSettingsService,
                                       BingoStepGameBuyService bingoStepGameBuyService,
                                       LogRepository logRepository,
                                       GrpcGoslotoAccrualClient accrualClient,
                                       PaymentRulesService paymentRulesService,
                                       AppProperties appProperties) {
        super(userSessionService, bingoStepGameBuyService, accrualClient,
                paymentRulesService, appProperties, logRepository);
        this.bonusGameSettingsService = bonusGameSettingsService;
    }

    @Override
    protected BonusGameSettingsService getBonusGameSettingsService() {
        return bonusGameSettingsService;
    }

    @Override
    protected BonusGameSpecType getExpectedSpec() {
        return BonusGameSpecType.BINGO_STEP;
    }

    @Override
    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
        if (isIntervalGame(gameBuy.getGameType())) {
            return handleIntervalBuy(gameBuy, bonusGameSettingsService);
        }
        return super.buyGame(gameBuy);
    }

    @Override
    protected Mono<GameCompleteResult> doCompleteBonusGame(UserSession userSession,
                                                           Boolean isWin,
                                                           int score,
                                                           int avscore,
                                                           String mobile) {
        return Mono.error(new UnsupportedOperationException(
                "BingoStepGameProcessService does not support completeBonusGame"));
    }
}
