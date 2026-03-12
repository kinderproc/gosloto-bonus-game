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
import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.model.SessionState;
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

@Slf4j
@Service
public class DefaultBuyService {

    private static final String TRANSACTION_PATH = "bonus-games";
    private static final String REASON = "ZQUEST";
    private static final String PRODUCT_CODE = "29300";
    private static final String TERMINAL = "1035";
    private static final String ACTION_TYPE = "PAY";
    private static final String PRICE_KEY = "price";
    private static final String MOBILE_KEY = "mobile";
    private static final String REASON_KEY = "reason";
    private static final String PRODUCT_CODE_KEY = "productCode";
    private static final String DESCRIPTION_KEY = "description";
    private static final String TERMINAL_KEY = "terminal";
    private static final String ACTION_TYPE_KEY = "action";
    private static final String GAME_TYPE_KEY = "game_type";
    private static final String MNEMONIC_KEY = "game_mnemonic";
    private static final String PAYMENT_KIND_KEY = "payment_kind";
    private static final String PAYMENT_ID_KEY = "payment_id";
    private static final String INTERVAL_SUFFIX = "_INTERVAL";

    protected final BonusGameSettingsService bonusGameSettingsService;
    protected final UserSessionService userSessionService;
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
                             PaymentRulesService paymentRulesService) {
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
    }

    public Mono<BonusGameBuyStatus> buyGame(BonusGameBuy gameBuy, Double calculatedPrice, boolean needConsume) {
        return Mono.defer(() -> {
                    var validate = validateGameBuy(gameBuy);
                    if (StringUtils.isNotBlank(validate)) {
                        return Mono.just(BonusGameBuyStatus.error(validate));
                    }

                    boolean isInterval = gameBuy.getGameType() != null && gameBuy.getGameType().endsWith(INTERVAL_SUFFIX);
                    int actualMode = isInterval ? 1 : gameBuy.getMode();
                    if (isInterval) {
                        log.debug("Interval game detected, forcing mode to 1 (Easy). Original mode: {}", gameBuy.getMode());
                    }

                    String mnemonicForRules = gameBuy.getGameType();
                    String baseMnemonic = isInterval
                            ? gameBuy.getGameType().substring(0, gameBuy.getGameType().length() - INTERVAL_SUFFIX.length())
                            : gameBuy.getGameType();

                    // Fetch rules for the requested game type, fallback to base mnemonic for interval games if needed
                    Mono<PaymentRuleEntity> ruleMono = paymentRulesService.getRulesByMnemonic(mnemonicForRules)
                            .filter(rule -> Objects.equals(rule.getMode(), actualMode))
                            .next()
                            .switchIfEmpty(Mono.defer(() -> {
                                if (isInterval) {
                                    log.debug("No specific rule for interval game {}, trying base game {}", mnemonicForRules, baseMnemonic);
                                    return paymentRulesService.getRulesByMnemonic(baseMnemonic)
                                            .filter(rule -> Objects.equals(rule.getMode(), actualMode))
                                            .next();
                                }
                                return Mono.empty();
                            }));

                    return ruleMono
                            .flatMap(rule -> {
                                if ("CURRENCY".equals(rule.getPaymentKind()) && StringUtils.isBlank(rule.getPaymentId())) {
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
                            .switchIfEmpty(Mono.just(BonusGameBuyStatus.error("Payment rule not found for this mode")));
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
        long creditValue = "BONUS".equals(rule.getPaymentKind()) ? finalPrice * 100 : finalPrice;
        Map<String, String> details = new HashMap<>();
        details.put(MOBILE_KEY, buy.getMobile());
        details.put(REASON_KEY, REASON);
        details.put(DESCRIPTION_KEY, "Purchase " + buy.getGameType());
        details.put(PRODUCT_CODE_KEY, PRODUCT_CODE);
        details.put(TERMINAL_KEY, TERMINAL);
        details.put(ACTION_TYPE_KEY, ACTION_TYPE);
        details.put(PRICE_KEY, String.valueOf(finalPrice));
        details.put(GAME_TYPE_KEY, buy.getGameType());
        details.put(MNEMONIC_KEY, buy.getGameType());
        details.put(PAYMENT_KIND_KEY, rule.getPaymentKind());
        details.put(PAYMENT_ID_KEY, rule.getPaymentId() != null ? rule.getPaymentId() : "BONUS_WALLET");
        var creditRequest = TransactionalCreditRequestDto.builder()
                .transactionId(sessionUuid.toString())
                .transactionPath(TRANSACTION_PATH)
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

        boolean isInterval = buy.getGameType() != null && buy.getGameType().endsWith(INTERVAL_SUFFIX);
        int actualMode = isInterval ? 1 : buy.getMode();
        if (isInterval) {
            log.debug("Interval game session creation: forcing mode to 1.");
        }

        var bonusGameType = BonusGameType.valueOf(buy.getGameType());
        var randomIds = prizeService.getRandomIds(bonusGameType, actualMode, buy.getPrice(), true);
        var platformOs = resolvePlatformOs(buy.getDevicePlatform());

        BonusGameBuyDto buyDto = new BonusGameBuyDto()
                .setUserId(buy.getUserId())
                .setGameType(buy.getGameType())
                .setMode(actualMode) // Use actualMode (forced 1 for interval)
                .setModePrice(buy.getPrice());

        BonusGameBuyExecuteData executeData = new BonusGameBuyExecuteData(rule.getPaymentKind(), rule.getPaymentId())
                .setBonusGameBuy(buyDto)
                .setNewUUID(sessionUuid)
                .setSapTransactionId(sessionUuid.toString())
                .setPlatform(platformOs.getLeft())
                .setOs(platformOs.getRight())
                .setRewardsIds(randomIds)
                .setPrice(price)
                .setMultiplier(buy.getGameData() != null ? buy.getGameData().getMultiplier() : 1.0)
                .setCoupons(buy.getGameData() != null ?
                        BonusGameBuyExecuteDataMapper.MAPPER.toBonusGameBuyCouponDtoList(buy.getGameData().getCoupons()) : List.of());

        BonusGameBuyExecuteStrategy strategy = bonusGameTypeBonusGameBuyExecuteStrategyMap.get(bonusGameType);
        if (strategy == null && isInterval) {
            String baseName = bonusGameType.name().substring(0, bonusGameType.name().length() - INTERVAL_SUFFIX.length());
            try {
                BonusGameType baseType = BonusGameType.valueOf(baseName);
                strategy = bonusGameTypeBonusGameBuyExecuteStrategyMap.get(baseType);
                log.debug("Using base strategy {} for interval game {}", baseType, bonusGameType);
            } catch (IllegalArgumentException e) {
                log.warn("Base game type {} not found for interval game {}", baseName, bonusGameType);
            }
        }

        final BonusGameBuyExecuteStrategy finalStrategy = strategy;

        return (finalStrategy != null ? finalStrategy : (BonusGameBuyExecuteStrategy) data -> {
            var bet = BetDataService.toJsonBetData(actualMode, price,
                    bonusGameSettingsService.getPriceIndex(bonusGameType, price));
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
                                    platformOs.getLeft(),
                                    platformOs.getRight()
                            )
                            .doOnNext(uuid -> logRepository.log(new NewBonusGameSessionMessage(
                                    buy.getGameType(),
                                    price,
                                    rewards.stream().map(Reward::getValue).mapToInt(Integer::intValue).sum(),
                                    NewBonusGameSessionMessage.SessionState.CREATE)))
                    );
        })
                .execute(executeData)
                .map(uuid -> new BonusGameBuyStatus(PurchaseStatus.SUCCESS, uuid))
                .defaultIfEmpty(BonusGameBuyStatus.error("Error during session initialization"));
    }

    protected Mono<RewardResponseDto> executeOnlyCredit(UUID sessionUuid, String paymentKind, String paymentId,
                                                        Double price, String mobile, Long userId, String gameType) {
        long finalPrice = Math.round(price);
        long creditValue = "BONUS".equals(paymentKind) ? finalPrice * 100 : finalPrice;
        Map<String, String> details = new HashMap<>();
        details.put("mobile", mobile);
        details.put("price", String.valueOf(finalPrice));
        details.put("game_type", gameType);
        details.put("payment_kind", paymentKind);
        details.put("payment_id", paymentId != null ? paymentId : "BONUS_WALLET");
        var creditRequest = TransactionalCreditRequestDto.builder()
                .transactionId(sessionUuid.toString())
                .transactionPath(TRANSACTION_PATH)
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

        boolean isInterval = gameBuy.getGameType().endsWith(INTERVAL_SUFFIX);
        String settingsGameTypeStr = gameBuy.getGameType();
        if (isInterval) {
            settingsGameTypeStr = gameBuy.getGameType().substring(0, gameBuy.getGameType().length() - INTERVAL_SUFFIX.length());
        }

        BonusGameType settingsGameType;
        try {
            settingsGameType = BonusGameType.valueOf(settingsGameTypeStr);
        } catch (IllegalArgumentException e) {
            return "game type not found";
        }

        var gameModes = bonusGameSettingsService.getModes(settingsGameType).stream()
                .map(Mode::getNumber).toList();

        // For interval games, we enforce mode 1 later, but we check here if mode 1 is valid for the base game.
        int validationMode = isInterval ? 1 : gameBuy.getMode();

        if (!gameModes.contains(validationMode)) {
            return "mode not found";
        }

        var gamePrice = bonusGameSettingsService.getModes(settingsGameType).stream()
                .filter(mode -> mode.getNumber().equals(validationMode))
                .map(Mode::getPrice).toList();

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