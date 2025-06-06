package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.DefaultBuyService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class LotteryGameProcessService implements BonusGameProcessHandler {

  private final BonusGameSettingsService bonusGameSettingsService;
  private final DefaultBuyService defaultBuyService;

  @Override
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.LOTTERY.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    return defaultBuyService.buyGame(gameBuy, true);
  }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    //TODO будет реализовано в https://jira.tccenter.ru/browse/STLT-26667
    return Mono.empty();
  }

  @Override
  public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, int score, int avscore,
                                                    String mobile) {
    //TODO будет реализовано в https://jira.tccenter.ru/browse/STLT-26668
    return Mono.empty();
  }
}
