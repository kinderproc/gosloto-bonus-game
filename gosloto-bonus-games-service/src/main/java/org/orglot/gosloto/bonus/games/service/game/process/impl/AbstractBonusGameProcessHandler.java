package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.DefaultBuyService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractBonusGameProcessHandler implements BonusGameProcessHandler {

  protected final UserSessionService userSessionService;
  protected final DefaultBuyService defaultBuyService;

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    return defaultBuyService.buyGame(gameBuy, gameBuy.getPrice().doubleValue(), true)
      .elapsed()
      .doOnNext(t -> {
        long ms = t.getT1();
        if (ms > 3000) {
          log.warn("Slow: {}({}, {}, {}) took {} ms", "AbstractBonusGameProcessHandler.buyGame", gameBuy, gameBuy.getPrice(), true, ms);
        }
      })
      .map(Tuple2::getT2);
  }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    var playedNumbers = session.getPlayedNumbers();
    return switch (session.getSessionState()) {
      case COMPLETED -> {
        BonusGamePlayStatus status = new BonusGamePlayStatus(PlayStatusResponse.SUCCESS, session.getUuid());
        status.setNumbers(playedNumbers);
        yield Mono.just(status);
      }
      case EXPIRED -> Mono.just(new BonusGamePlayStatus(PlayStatusResponse.ERROR, session.getUuid()));
      case IN_PROGRESS -> {
        BonusGamePlayStatus status = new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, session.getPrize(), session.getUuid());
        status.setNumbers(playedNumbers);
        yield Mono.just(status);
      }
      default -> userSessionService.playUserSession(session.getUuid())
          .map(updatedSession -> {
            BonusGamePlayStatus status = new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS, session.getPrize(), session.getUuid());
            status.setNumbers(playedNumbers);
            return status;
          });
    };
  }
}
