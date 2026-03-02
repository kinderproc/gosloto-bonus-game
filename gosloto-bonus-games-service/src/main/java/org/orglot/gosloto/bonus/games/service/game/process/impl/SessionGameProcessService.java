package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.BetJsonParser;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.ConsumablesService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.SessionGameBuyService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;
import static org.orglot.gosloto.bonus.games.service.PrizeService.NO_WIN;

/**
 * Сервис для сессионных игр.
 * Данный тип игр сохраняет состояние сессии внутри json в поле user_sessions.bet (consumables - список испоьзованных ресурсов)
 */
@Slf4j
@Service
public class SessionGameProcessService extends AbstractBonusGameProcessHandler {

  private final PurchaseService purchaseService;
  private final LogRepository logRepository;
  private final RewardService rewardService;
  private final BonusGameSettingsService bonusGameSettingsService;
  private final BetJsonParser betJsonParser;
  private final ConsumablesService consumablesService;

  public SessionGameProcessService(UserSessionService userSessionService,
                                   PurchaseService purchaseService,
                                   LogRepository logRepository,
                                   RewardService rewardService,
                                   BonusGameSettingsService bonusGameSettingsService,
                                   SessionGameBuyService sessionGameBuyService,
                                   BetJsonParser betJsonParser,
                                   ConsumablesService consumablesService) {
    super(userSessionService, sessionGameBuyService);
    this.purchaseService = purchaseService;
    this.logRepository = logRepository;
    this.rewardService = rewardService;
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.betJsonParser = betJsonParser;
    this.consumablesService = consumablesService;
  }

  /**
   * Проверяет, поддерживает-ли сервис данный тип игры
   *
   * @param game - тип игры
   * @return поддерживается да/нет
   */
  @Override
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.SESSION.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    if (gameBuy.getConsumableUUID() != null && gameBuy.getSessionUUID() == null) {
      return Mono.just(BonusGameBuyStatus.error("Session UUID required to buy consumable"));
    }
    return super.buyGame(gameBuy)
      .elapsed()
      .doOnNext(t -> {
        long ms = t.getT1();
        if (ms > 3000) {
          log.warn("Slow: {}({}) took {} ms", "SessionGameProcessService.buyGame", gameBuy, ms);
        }
      })
      .map(Tuple2::getT2);
  }

  /**
   * Завершение бонусной игры
   *
   * @param userSession ДТО сессии
   * @param isWin
   * @param score
   * @param avscore
   * @param mobile      телефон пользователя
   * @return ДТО с результатом завершения игры
   */
  @Override
  public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, int score, int avscore,
                                                    String mobile) {
    if (userSession.getSessionState() == SessionState.COMPLETED || userSession.getSessionState() == SessionState.EXPIRED) {
      int total = (userSession.getPrize() == null) ? NO_WIN : userSession.getPrize().stream().mapToInt(Integer::intValue).sum();
        return Mono.just(GameCompleteResult.builder()
          .totalPrize(total)
          .status(PlayStatusResponse.SUCCESS)
          .build());
    }

    var prizeSum = (userSession.getPrize() == null) ? 0 : userSession.getPrize().stream().mapToInt(Integer::intValue).sum();
    var reward = rewardService.getAndApplyRewards(userSession, mobile);
    if (prizeSum > 0) {
      return purchaseService.refillBonus(prizeSum, BonusRefillReason.ZBONUS_SHOP.name(), mobile,
          userSession.getUuid(), null, null, userSession.getGameType())
          .filter(refillSuccess -> refillSuccess)
          .flatMap(refillSuccess -> userSessionService.endUserSession(userSession.getUuid()))
          .doOnNext(endUserSession ->
            logRepository.log(new NewBonusGameSessionMessage(
              userSession.getGameType(), null, prizeSum,
              NewBonusGameSessionMessage.SessionState.COMPLETED
            ))
          )
            .flatMap(result -> reward.map(rewards -> GameCompleteResult.builder()
                .rewards(rewards)
                .totalPrize(prizeSum)
                .status(PlayStatusResponse.SUCCESS)
                .build()))
            .switchIfEmpty(Mono.just(GameCompleteResult.error(REFILL_ERROR)))
            .doOnError(error -> log.error("Error when completeBonusGame with prize: {}", error.getMessage()));
      } else {
        return userSessionService.endUserSession(userSession.getUuid())
          .doOnNext(endUserSession ->
            logRepository.log(new NewBonusGameSessionMessage(
              userSession.getGameType(), null, prizeSum,
              NewBonusGameSessionMessage.SessionState.COMPLETED
            ))
          )
          .flatMap(result -> reward.map(rewards -> GameCompleteResult.builder()
            .rewards(rewards)
            .totalPrize(prizeSum)
            .status(PlayStatusResponse.SUCCESS)
            .build()))
          .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
      }
  }

  /**
   * Запуск игры
   *
   * @param session    ДТО сессии
   * @param modeNumber режим игры
   * @return ДТО с результатом игры
   */
  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
      return super.play(session, modeNumber)
          .flatMap(status ->
              betJsonParser.parseConsumablesOrEmptyReactive(session.getBet())
                  .flatMap(used -> consumablesService.fillAllConsumables(status, session.getGameType(), used))
          );
  }
}
