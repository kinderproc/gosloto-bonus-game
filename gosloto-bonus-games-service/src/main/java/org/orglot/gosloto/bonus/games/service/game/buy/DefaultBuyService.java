package org.orglot.gosloto.bonus.games.service.game.buy;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.request.TransactionalCreditRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.model.PaymentKind;
import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.bonus.games.service.strategy.mapper.BonusGameBuyExecuteDataMapper;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyDto;
import org.orglot.gosloto.bonus.games.service.strategy.model.BonusGameBuyExecuteData;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.components.log.message.NewBonusGameSessionMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.ACTION_TYPE_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.ACTION_TYPE_VALUE;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.BONUS_WALLET_DEFAULT;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.CONSUMABLE_ID_KEY;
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
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.SESSION_ID_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.TERMINAL_KEY;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.TERMINAL_VALUE;
import static org.orglot.gosloto.bonus.games.model.TransactionDetailsConstants.TRANSACTION_PATH_GAMES;

@Slf4j
@Service
public class DefaultBuyService {

  protected final BonusGameSettingsService bonusGameSettingsService;
  protected final UserSessionService userSessionService;
  protected final AppProperties appProperties;
  private final LogRepository logRepository;
  private final RewardService rewardService;
  private final PrizeService prizeService;
  private final Map<BonusGameType, BonusGameBuyExecuteStrategy> bonusGameTypeBonusGameBuyExecuteStrategyMap;
  private final UserPuzzleCollectionService puzzleCollectionService;
  private final GrpcGoslotoAccrualClient grpcGoslotoAccrualClient;
  private final PaymentRulesService paymentRulesService;

  public DefaultBuyService(UserSessionService userSessionService,
                           LogRepository logRepository,
                           RewardService rewardService,
                           PrizeService prizeService,
                           BonusGameSettingsService bonusGameSettingsService,
                           List<BonusGameBuyExecuteStrategy> bonusGameTypeBonusGameBuyExecuteStrategyList,
                           UserPuzzleCollectionService puzzleCollectionService,
                           GrpcGoslotoAccrualClient grpcGoslotoAccrualClient,
                           PaymentRulesService paymentRulesService,
                           AppProperties appProperties) {
    this.userSessionService = userSessionService;
    this.logRepository = logRepository;
    this.rewardService = rewardService;
    this.prizeService = prizeService;
    this.bonusGameSettingsService = bonusGameSettingsService;
    this.bonusGameTypeBonusGameBuyExecuteStrategyMap = bonusGameTypeBonusGameBuyExecuteStrategyList
        .stream()
        .collect(Collectors.toMap(BonusGameBuyExecuteStrategy::getGameType, Function.identity()));
    this.puzzleCollectionService = puzzleCollectionService;
    this.grpcGoslotoAccrualClient = grpcGoslotoAccrualClient;
    this.paymentRulesService = paymentRulesService;
    this.appProperties = appProperties;
  }

  public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Double calculatedPrice, boolean needConsume) {
    return Mono.defer(() -> {
          var validate = validateGameBuy(gameBuy);
          if (StringUtils.isNotBlank(validate)) {
            return Mono.just(BonusGameBuyStatus.error(validate));
          }
            String mnemonic = bonusGameSettingsService.getBaseGameType(gameBuy.getGameType());
          return paymentRulesService.getRulesByMnemonic(mnemonic)
              .filter(rule -> {
                if (!Objects.equals(rule.getMode(), gameBuy.getMode())) {
                  return false;
                }
                if (StringUtils.isBlank(rule.getPaymentValue())) {
                  return false;
                }
                return Objects.equals(Integer.valueOf(rule.getPaymentValue()), gameBuy.getPrice());
              })
              .next()
              .flatMap(rule -> {
                if (PaymentKind.CURRENCY.name().equals(rule.getPaymentKind()) && StringUtils.isBlank(rule.getPaymentId())) {
                  return Mono.just(BonusGameBuyStatus.error("payment_id is required for CURRENCY games"));
                }
                return userSessionService.findByUserIdAndGameTypeAndPayment(
                        gameBuy.getUserId(),
                        gameBuy.getGameType(),
                        rule.getPaymentKind(),
                        rule.getPaymentId(),
                        List.of(SessionState.START, SessionState.IN_PROGRESS))
                    .map(oldSession -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, oldSession.getUuid()))
                    .switchIfEmpty(Mono.defer(() -> {
                      if (needConsume) {
                        return executeAccrualTransactionAndCreateSession(gameBuy, rule, calculatedPrice);
                      }
                      return handleSessionCreation(gameBuy, rule, calculatedPrice.intValue(), UUID.randomUUID());
                    }));
              })
              .switchIfEmpty(Mono.just(BonusGameBuyStatus.error("Payment rule not found for this mode and price")));
        })
        .flatMap(response ->
            puzzleCollectionService.givePuzzleItemToUser(gameBuy.getPuzzleItemId(), gameBuy.getUserId())
                .onErrorResume(error -> {
                  log.error("Error when givePuzzleItemToUser: {} {}", error.getMessage(), gameBuy);
                  return Mono.just(Boolean.TRUE);
                })
                .then(Mono.just(response))
        );
  }

  protected Mono<BonusGameBuyStatus> executeAccrualTransactionAndCreateSession(BonusGameBuy buy,
                                                                               PaymentRuleEntity rule,
                                                                               Double price) {
    UUID sessionUuid = UUID.randomUUID();
    long finalPrice = Math.round(price);
    long creditValue = PaymentKind.BONUS.name().equals(rule.getPaymentKind()) ?
        finalPrice * 100 :
        finalPrice;
    Map<String, String> details = new HashMap<>();
    details.put(MOBILE_KEY, buy.getMobile());
    details.put(REASON_KEY, REASON_VALUE);
    details.put(DESCRIPTION_KEY, "Purchase " + buy.getGameType());
    details.put(PRODUCT_CODE_KEY, appProperties.getProductCode());
    details.put(TERMINAL_KEY, TERMINAL_VALUE);
    details.put(ACTION_TYPE_KEY, ACTION_TYPE_VALUE);
    details.put(PRICE_KEY, String.valueOf(creditValue));
    details.put(GAME_TYPE_KEY, buy.getGameType());
    details.put(GAME_MNEMONIC_KEY, buy.getGameType());
    details.put(PAYMENT_KIND_KEY, rule.getPaymentKind());
    details.put(PAYMENT_ID_KEY, rule.getPaymentId() != null ? rule.getPaymentId() : BONUS_WALLET_DEFAULT);
    var creditRequest = TransactionalCreditRequestDto.builder()
        .transactionId(sessionUuid.toString())
        .transactionPath(TRANSACTION_PATH_GAMES)
        .transactionDetails(details)
        .userId(buy.getUserId())
        .createIfNotExists(true)
        .rawCredit(TransactionalCreditRequestDto.CreditDto.builder()
            .creditValueType(rule.getPaymentKind())
            .creditCurrencyId(rule.getPaymentId())
            .value(creditValue)
            .build())
        .build();
    log.debug("Sending credit request to accrual: {}", creditRequest);
    return grpcGoslotoAccrualClient.transactionalOperations().credit(creditRequest)
        .flatMap(rewardResponse -> {
          if (rewardResponse.getError() != null) {
            log.error("Accrual credit failed: {}", rewardResponse.getError().getMessage());
            return Mono.just(new BonusGameBuyStatus(rewardResponse.getError().getMessage()));
          }
          return handleSessionCreation(buy, rule, (int) finalPrice, sessionUuid);
        })
        .onErrorResume(e -> {
          log.error("gRPC call to accrual/credit failed: {}", e.getMessage());
          return Mono.just(BonusGameBuyStatus.error("Financial transaction failed"));
        });
  }

  protected Mono<BonusGameBuyStatus> handleSessionCreation(BonusGameBuy buy, PaymentRuleEntity rule,
                                                           Integer price, UUID sessionUuid) {
    var bonusGameType = BonusGameType.valueOf(buy.getGameType());
    var randomIds = prizeService.getRandomIds(bonusGameType, buy.getMode(), buy.getPrice(), true);
    var platformOs = resolvePlatformOs(buy.getDevicePlatform());
    var platform = platformOs.getLeft();
    var os = platformOs.getRight();
    BonusGameBuyDto buyDto = new BonusGameBuyDto()
        .setUserId(buy.getUserId())
        .setGameType(buy.getGameType())
        .setMode(buy.getMode())
        .setModePrice(buy.getPrice());
    BonusGameBuyExecuteData executeData = new BonusGameBuyExecuteData(rule.getPaymentKind(), rule.getPaymentId(), buy.getGame())
        .setBonusGameBuy(buyDto)
        .setNewUUID(sessionUuid)
        .setSapTransactionId(sessionUuid.toString())
        .setPlatform(platform)
        .setOs(os)
        .setRewardsIds(randomIds)
        .setPrice(price)
        .setMultiplier(buy.getGameData() != null ? buy.getGameData().getMultiplier() : 1.0)
        .setCoupons(buy.getGameData() != null ?
            BonusGameBuyExecuteDataMapper.MAPPER.toBonusGameBuyCouponDtoList(buy.getGameData().getCoupons()) : List.of());
    return bonusGameTypeBonusGameBuyExecuteStrategyMap.getOrDefault(
            bonusGameType,
            data -> {
              var bet = BetDataService.toJsonBetData(buy.getMode(), price,
                  bonusGameSettingsService.getPriceIndex(bonusGameType, price), buy.getGame());
              return rewardService.getRandomRewardsByRandomIds(randomIds)
                  .collectList()
                  .defaultIfEmpty(List.of())
                  .flatMap(rewards -> userSessionService
                      .createUserSession(
                          sessionUuid,
                          buy.getGameType(),
                          rule.getPaymentKind(),
                          rule.getPaymentId(),
                          buy.getUserId(),
                          bet,
                          sessionUuid.toString(),
                          rewards.stream().map(Reward::getValue).toList(),
                          platform,
                          os
                      )
                      .doOnNext(uuid -> logRepository.log(new NewBonusGameSessionMessage(
                          buy.getGameType(),
                          price,
                          rewards.stream().map(Reward::getValue).mapToInt(Integer::intValue).sum(),
                          NewBonusGameSessionMessage.SessionState.CREATE)))
                  );
            }
        )
        .execute(executeData)
        .map(uuid -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid))
        .defaultIfEmpty(BonusGameBuyStatus.error("Error during session initialization"));
  }

  protected Mono<RewardResponseDto> executeOnlyCredit(UUID transactionId, UUID sessionUuid, String consumableUuid,
                                                      String paymentKind, String paymentId,
                                                      Double price, String mobile, Long userId, String gameType) {
    long finalPrice = Math.round(price);
    long creditValue = PaymentKind.BONUS.name().equals(paymentKind) ?
        finalPrice * 100 :
        finalPrice;
    Map<String, String> details = new HashMap<>();
    details.put(MOBILE_KEY, mobile);
    details.put(PRICE_KEY, String.valueOf(creditValue));
    details.put(GAME_TYPE_KEY, gameType);
    details.put(PAYMENT_KIND_KEY, paymentKind);
    details.put(PAYMENT_ID_KEY, paymentId != null ? paymentId : BONUS_WALLET_DEFAULT);
    details.put(REASON_KEY, REASON_VALUE);
    details.put(DESCRIPTION_KEY, "Purchase consumable " + gameType);
    details.put(PRODUCT_CODE_KEY, appProperties.getProductCode());
    details.put(TERMINAL_KEY, TERMINAL_VALUE);
    details.put(ACTION_TYPE_KEY, ACTION_TYPE_VALUE);
    details.put(GAME_MNEMONIC_KEY, gameType);
    details.put(SESSION_ID_KEY, sessionUuid.toString());
    if (consumableUuid != null) {
      details.put(CONSUMABLE_ID_KEY, consumableUuid);
    }
    var creditRequest = TransactionalCreditRequestDto.builder()
        .transactionId(transactionId.toString())
        .transactionPath(TRANSACTION_PATH_GAMES)
        .transactionDetails(details)
        .userId(userId)
        .createIfNotExists(true)
        .rawCredit(TransactionalCreditRequestDto.CreditDto.builder()
            .creditValueType(paymentKind)
            .creditCurrencyId(paymentId)
            .value(creditValue)
            .build())
        .build();
    return grpcGoslotoAccrualClient.transactionalOperations().credit(creditRequest);
  }

  protected String validateGameBuy(BonusGameBuy gameBuy) {
    if (Objects.isNull(gameBuy.getGameType())) {
      return "game type required";
    }
    if (Objects.isNull(gameBuy.getMobile())) {
      return "mobile required";
    }
    if (Objects.isNull(gameBuy.getMode()) || Objects.isNull(gameBuy.getPrice())) {
      return "mode required";
    }
    var gameModes = bonusGameSettingsService.getModes(BonusGameType.valueOf(gameBuy.getGameType())).stream()
        .map(Mode::getNumber).toList();
    var gamePrice = bonusGameSettingsService.getModes(BonusGameType.valueOf(gameBuy.getGameType())).stream()
        .filter(mode -> mode.getNumber().equals(gameBuy.getMode()))
        .map(Mode::getPrice).toList();
    if (!gameModes.contains(gameBuy.getMode())) {
      return "mode not found";
    }
    if (!gamePrice.contains(gameBuy.getPrice())) {
      return "price not found";
    }
    if (Objects.isNull(gameBuy.getUserId())) {
      return "user required";
    }
    return null;
  }

  private Pair<String, String> resolvePlatformOs(String platformFromHeader) {
    String platform = StringUtils.isBlank(platformFromHeader) ? "DESKTOP" : platformFromHeader;
    return Pair.of(platform, null);
  }
}
