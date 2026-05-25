package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.request.TransactionalDebitRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.PlayStatusResponse;
import org.orglot.gosloto.bonus.games.model.PaymentKind;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.DefaultBuyService;
import org.orglot.gosloto.bonus.games.service.game.process.BonusGameProcessHandler;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.ACTION_TYPE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.ACTION_TYPE_VALUE;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.BONUS_WALLET_DEFAULT;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.DESCRIPTION_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.GAME_MNEMONIC_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.GAME_TYPE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.MOBILE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.PAYMENT_ID_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.PAYMENT_KIND_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.PRICE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.PRODUCT_CODE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.REASON_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.REASON_VALUE;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.TERMINAL_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.TERMINAL_VALUE;
import static org.orglot.gosloto.bonus.games.service.game.constants.BonusGameConstants.INTERVAL_SUFFIX;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractBonusGameProcessHandler implements BonusGameProcessHandler {

  protected final UserSessionService userSessionService;
  protected final DefaultBuyService defaultBuyService;
  protected final GrpcGoslotoAccrualClient accrualClient;
  protected final PaymentRulesService paymentRulesService;
  protected final AppProperties appProperties;
  protected final LogRepository logRepository;

  @Override
  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy) {
    return defaultBuyService.buyGame(gameBuy, gameBuy.getPrice().doubleValue(), true);
  }

  @Override
  public Mono<BonusGamePlayStatus> play(@NonNull UserSession session, Integer modeNumber) {
    var playedNumbers = session.getPlayedNumbers();
    List<Integer> prizes = session.getPrize() != null ? session.getPrize() : PrizeService.LOSE_PRIZE;
    
    return switch (session.getSessionState()) {
      case COMPLETED -> {
        BonusGamePlayStatus status = BonusGamePlayStatus.builder()
            .status(PlayStatusResponse.SUCCESS)
            .sessionUUID(session.getUuid())
            .prizes(prizes)
            .build();
        status.setNumbers(playedNumbers);
        yield Mono.just(status);
      }
      case EXPIRED -> Mono.just(BonusGamePlayStatus.builder()
          .status(PlayStatusResponse.ERROR)
          .sessionUUID(session.getUuid())
          .prizes(PrizeService.LOSE_PRIZE)
          .build());
      case IN_PROGRESS -> {
        BonusGamePlayStatus status = BonusGamePlayStatus.builder()
            .status(PlayStatusResponse.IN_PROGRESS)
            .prizes(prizes)
            .sessionUUID(session.getUuid())
            .build();
        status.setNumbers(playedNumbers);
        yield Mono.just(status);
      }
      default -> userSessionService.playUserSession(session.getUuid())
          .map(updatedSession -> {
            BonusGamePlayStatus status = BonusGamePlayStatus.builder()
                .status(PlayStatusResponse.IN_PROGRESS)
                .prizes(prizes)
                .sessionUUID(session.getUuid())
                .build();
            status.setNumbers(playedNumbers);
            return status;
          });
    };
  }

  protected Mono<RewardResponseDto> executeDebit(UserSession session, int prizeSum, Boolean isWin, String mobile) {
    return executeDebit(session, prizeSum, isWin, mobile, null);
  }

  protected Mono<RewardResponseDto> executeDebit(UserSession session, int prizeSum, Boolean isWin, String mobile,
                                                 List<Integer> rewardRuleIds) {
    if (isIntervalGame(session.getGameType())) {
      return Mono.just(new RewardResponseDto());
    }

    String paymentKind = session.getPaymentKind() != null ?
        session.getPaymentKind() :
        PaymentKind.BONUS.name();
    String paymentId = session.getPaymentId();
    long debitValue = prizeSum;
    String gameType = session.getGameType();
    var bet = BetDataService.fromJsonBetData(session.getBet(), BetDataService.BET_DATA_TYPE_REF);
    int mode = BetDataService.getIntFromJsonString(bet.get(BetDataService.MODE));
    Object rawPrice = bet.get(BetDataService.MODE_PRICE) != null ? bet.get(BetDataService.MODE_PRICE) : bet.get(BetDataService.PRICE);
    if (rawPrice == null) {
      log.error("Failed to extract price from bet for session {}", session.getUuid());
      return Mono.just(new RewardResponseDto());
    }
    int price = BetDataService.getIntFromJsonString(rawPrice);
    return paymentRulesService.getRulesByMnemonic(session.getGameType())
        .filter(rule -> {
          if (!Objects.equals(rule.getMode(), mode)) {
            return false;
          }
          if (StringUtils.isBlank(rule.getPaymentValue())) {
            return false;
          }
          return Objects.equals(Integer.valueOf(rule.getPaymentValue()), price);
        })
        .next()
        .flatMap(rule -> {
          List<Integer> ruleIds = rewardRuleIds;
          if (ruleIds == null && isWin != null) {
            List<Long> ids = isWin ? rule.getWinRewardRuleIds() : rule.getLoseRewardRuleIds();
            if (!CollectionUtils.isEmpty(ids)) {
              ruleIds = ids.stream().map(Long::intValue).collect(Collectors.toList());
            }
          }
          TransactionalDebitRequestDto.DebitDto debitDto = null;
          if (debitValue > 0) {
            debitDto = TransactionalDebitRequestDto.DebitDto.builder()
                .type(paymentKind)
                .currencyId(session.getPaymentId())
                .value(debitValue)
                .build();
          }
          if (debitDto == null && CollectionUtils.isEmpty(ruleIds)) {
            return Mono.just(new RewardResponseDto());
          }
          Map<String, String> details = new HashMap<>();
          details.put(MOBILE_KEY, mobile);
          details.put(REASON_KEY, REASON_VALUE);
          details.put(DESCRIPTION_KEY, "Win " + gameType);
          details.put(PRODUCT_CODE_KEY, appProperties.getProductCode());
          details.put(TERMINAL_KEY, TERMINAL_VALUE);
          details.put(ACTION_TYPE_KEY, ACTION_TYPE_VALUE);
          details.put(PRICE_KEY, String.valueOf(debitValue));
          details.put(GAME_TYPE_KEY, gameType);
          details.put(GAME_MNEMONIC_KEY, gameType);
          details.put(PAYMENT_KIND_KEY, paymentKind);
          details.put(PAYMENT_ID_KEY, paymentId != null ? paymentId : BONUS_WALLET_DEFAULT);
          var request = TransactionalDebitRequestDto.builder()
              .transactionId(session.getUuid().toString())
              .transactionPath("bonus-games")
              .transactionDetails(details)
              .userId(session.getUserId())
              .createIfNotExists(true)
              .debit(debitDto)
              .rewardRuleIds(ruleIds)
              .build();
          log.debug("Execute debit for session {} game {} prizeSum={} paymentKind={} paymentId={} rewardRuleIds={}",
              session.getUuid(), gameType, prizeSum, paymentKind, paymentId, ruleIds);
          return accrualClient.transactionalOperations().debit(request)
              .flatMap(resp -> {
                log.debug("Debit response for session {} error={} rewards={}",
                    session.getUuid(), resp.getError(), resp.getRewards());
                if (resp.getError() != null) {
                  log.error("Debit operation returned error: {}", resp.getError());
                  return Mono.error(new RuntimeException("Debit failed: " + resp.getError().getMessage()));
                }
                return Mono.just(resp);
              });
        })
        .switchIfEmpty(Mono.just(new RewardResponseDto()));
  }

  protected boolean isIntervalGame(String gameType) {
    return gameType != null && gameType.endsWith(INTERVAL_SUFFIX);
  }

  @Override
  public boolean supportedGame(BonusGameType game) {
    BonusGameSpecType spec = getBonusGameSettingsService().getSpecType(game);
    return spec == getExpectedSpec() || spec == BonusGameSpecType.INTERVAL;
  }

  protected Mono<BonusGameBuyStatus> handleIntervalBuy(BonusGameBuy gameBuy,
                                                       BonusGameSettingsService settingsService) {
    String baseGameType = gameBuy.getGameType().substring(0,
        gameBuy.getGameType().length() - INTERVAL_SUFFIX.length());
    BonusGameType baseBonusType = BonusGameType.valueOf(baseGameType);
    var modes = settingsService.getModes(baseBonusType);
    var mode1 = modes.stream()
        .filter(m -> m.getNumber().equals(1))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException(
            "Mode 1 not found for game " + baseGameType));
    int price = mode1.getPrice();
    gameBuy.setMode(1);
    gameBuy.setPrice(price);
    return defaultBuyService.buyGame(gameBuy, (double) price, false);
  }

  protected Mono<GameCompleteResult> buildIntervalCompleteResult(UserSession userSession) {
    return userSessionService.endUserSession(userSession.getUuid(), PrizeService.LOSE_PRIZE)
        .map(endedSession -> GameCompleteResult.builder()
            .totalPrize(0)
            .status(PlayStatusResponse.SUCCESS)
            .build()
        );
  }

  @Override
  public final Mono<GameCompleteResult> completeBonusGame(UserSession userSession,
                                                          Boolean isWin,
                                                          int score,
                                                          int avscore,
                                                          String mobile) {
    if (isIntervalGame(userSession.getGameType())) {
      return buildIntervalCompleteResult(userSession)
          .doOnNext(result ->
              logRepository.log(new NewBonusGameSessionMessage(
                  userSession.getGameType(), null, 0,
                  NewBonusGameSessionMessage.SessionState.COMPLETED)
              )
          );
    }
    return doCompleteBonusGame(userSession, isWin, score, avscore, mobile);
  }

  protected abstract Mono<GameCompleteResult> doCompleteBonusGame(UserSession userSession,
                                                                  Boolean isWin,
                                                                  int score,
                                                                  int avscore,
                                                                  String mobile);

  protected abstract BonusGameSettingsService getBonusGameSettingsService();

  protected abstract BonusGameSpecType getExpectedSpec();

}
