package org.orglot.gosloto.bonus.games.service.game.process.impl;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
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

@RequiredArgsConstructor
public abstract class AbstractBonusGameProcessHandler implements BonusGameProcessHandler {

    private static final String REASON = "ZBONUS_SHOP";
    private static final String TERMINAL = "1035";
    private static final String ACTION_TYPE = "PAY";
    private static final String INTERVAL_SUFFIX = "_INTERVAL";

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
                        BonusGamePlayStatus status = new BonusGamePlayStatus(PlayStatusResponse.IN_PROGRESS,
                                session.getPrize(), session.getUuid());
                        status.setNumbers(playedNumbers);
                        return status;
                    });
        };
    }

    protected Mono<RewardResponseDto> executeDebit(UserSession session, int prizeSum, Boolean isWin, String mobile) {
        if (isIntervalGame(session.getGameType())) {
            return Mono.just(new RewardResponseDto());
        }
        return paymentRulesService.getRulesByMnemonic(session.getGameType())
                .filter(r -> {
                    try {
                        var bet = BetDataService.fromJsonBetData(session.getBet(), BetDataService.BET_DATA_TYPE_REF);
                        Integer mode = BetDataService.getIntFromJsonString(bet.get("mode"));
                        return Objects.equals(r.getMode(), mode);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .next()
                .flatMap(rule -> {
                    long debitValue = "BONUS".equals(session.getPaymentKind()) ? prizeSum * 100L : prizeSum;
                    List<Integer> ruleIds = null;
                    if (isWin != null) {
                        List<Long> ids = isWin ? rule.getWinRewardRuleIds() : rule.getLoseRewardRuleIds();
                        if (!CollectionUtils.isEmpty(ids)) {
                            ruleIds = ids.stream().map(Long::intValue).collect(Collectors.toList());
                        }
                    }
                    TransactionalDebitRequestDto.DebitDto debitDto = null;
                    if (debitValue > 0) {
                        debitDto = TransactionalDebitRequestDto.DebitDto.builder()
                                .type(session.getPaymentKind())
                                .currencyId(session.getPaymentId())
                                .value(debitValue)
                                .build();
                    }
                    if (debitDto == null && CollectionUtils.isEmpty(ruleIds)) {
                        return Mono.just(new RewardResponseDto());
                    }
                    Map<String, String> details = new HashMap<>();
                    details.put("mobile", mobile != null ? mobile : "");
                    details.put("reason", REASON);
                    details.put("description", "Win " + session.getGameType());
                    details.put("productCode", appProperties.getProductCode());
                    details.put("terminal", TERMINAL);
                    details.put("action", ACTION_TYPE);
                    details.put("price", String.valueOf(debitValue));
                    details.put("game_type", session.getGameType());
                    details.put("game_mnemonic", session.getGameType());
                    details.put("payment_kind", session.getPaymentKind());
                    details.put("payment_id", session.getPaymentId() != null ? session.getPaymentId() : "BONUS_WALLET");

                    var request = TransactionalDebitRequestDto.builder()
                            .transactionId(session.getUuid().toString())
                            .transactionPath("bonus-games")
                            .transactionDetails(details)
                            .userId(session.getUserId())
                            .createIfNotExists(true)
                            .debit(debitDto)
                            .rewardRuleIds(ruleIds)
                            .build();
                    return accrualClient.transactionalOperations().debit(request)
                            .flatMap(resp -> {
                                if (resp.getError() != null) {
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
        return userSessionService.endUserSession(userSession.getUuid(), List.of(PrizeService.NO_WIN))
                .map(endedSession -> GameCompleteResult.builder()
                        .totalPrize(0)
                        .status(PlayStatusResponse.SUCCESS)
                        .build());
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
                                    NewBonusGameSessionMessage.SessionState.COMPLETED))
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
