package org.orglot.gosloto.bonus.games.service.game.process.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.client.operation.bonusrefill.model.BonusRefillReason;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.ConsumableRepository;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.DefaultBuyService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Objects;

import static org.orglot.bonus.games.model.response.GameCompleteResult.REFILL_ERROR;
import static org.orglot.gosloto.bonus.games.service.PrizeService.NO_WIN;

@Slf4j
@Service
public class SessionGameProcessService extends AbstractBonusGameProcessHandler {

  private final PurchaseService purchaseService;
  private final LogRepository logRepository;
  private final RewardService rewardService;
  private final BonusGameSettingsService bonusGameSettingsService;
  private final ObjectMapper mapper = new ObjectMapper()
          .registerModule(new JavaTimeModule())
          .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  public SessionGameProcessService(UserSessionService userSessionService,
                                   PurchaseService purchaseService,
                                   LogRepository logRepository,
                                   RewardService rewardService,
                                   BonusGameSettingsService bonusGameSettingsService,
                                   DefaultBuyService defaultBuyService) {
    super(userSessionService, defaultBuyService);
    this.purchaseService = purchaseService;
    this.logRepository = logRepository;
    this.rewardService = rewardService;
    this.bonusGameSettingsService = bonusGameSettingsService;
  }

  @Override
  public boolean supportedGame(BonusGameType game) {
    return BonusGameSpecType.SESSION.equals(bonusGameSettingsService.getSpecType(game));
  }

  @Override
  public Mono<GameCompleteResult> completeBonusGame(@NonNull UserSession userSession, Boolean isWin, int score, int avscore,
                                                    String mobile) {
    return Mono.just(userSession)
        .filter(session -> !List.of(SessionState.COMPLETED, SessionState.EXPIRED).contains(session.getSessionState()))
        .flatMap(session -> {
          var prizeSum = userSession.getPrize().stream().mapToInt(Integer::intValue).sum();
          var reward = rewardService.getAndApplyRewards(userSession, mobile);
          if (prizeSum > 0) {
            return Mono.fromCallable(() ->
                    purchaseService.refillBonus(prizeSum, BonusRefillReason.ZBONUS_SHOP.name(), mobile,
                        userSession.getUuid(), null, null, session.getGameType()))
                .filter(refillSuccess -> refillSuccess)
                .flatMap(refillSuccess -> userSessionService.endUserSession(session.getUuid()))
                .doOnNext(endUserSession ->
                    logRepository.log(new NewBonusGameSessionMessage(
                        session.getGameType(), null, prizeSum,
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
            return userSessionService.endUserSession(session.getUuid())
                .doOnNext(endUserSession ->
                    logRepository.log(new NewBonusGameSessionMessage(
                        session.getGameType(), null, prizeSum,
                        NewBonusGameSessionMessage.SessionState.COMPLETED
                    ))
                )
                .flatMap(result -> reward.map(rewards -> GameCompleteResult.builder()
                    .rewards(rewards)
                    .totalPrize(prizeSum)
                    .status(PlayStatusResponse.SUCCESS)
                    .build()));
          }
        })
        .switchIfEmpty(Mono.just(GameCompleteResult.builder()
            .totalPrize(Objects.isNull(userSession.getPrize()) ? NO_WIN :
                userSession.getPrize().stream().mapToInt(Integer::intValue).sum())
            .status(PlayStatusResponse.SUCCESS)
            .build())
        )
        .doOnError(error -> log.error("Error when completeBonusGame: {}", error.getMessage()));
  }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
      return super.play(session, modeNumber)
          .map(status -> {
              String bet = session.getBet();

              if (bet == null || bet.isBlank()) {
                  log.error("Can't parse consumables. Bet field is blank for session {}", session.getUuid());
                  status.setConsumables(List.of());
                  return  status;
              }

              try {
                  List<Consumable> consumables = mapper.readValue(session.getBet(), new TypeReference<>() {
                  });
                  status.setConsumables(consumables);
              } catch (Exception e) {
                  status.setConsumables(List.of());
                  log.error("Error when parsing consumables: {}", e.getMessage(), e);
              }

              return status;
          });
  }
}
