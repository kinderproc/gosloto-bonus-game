package org.orglot.gosloto.bonus.games.service.game.process.impl;

import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.request.TransactionalDebitRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.gosloto.bonus.accrual.operations.TransactionalOperations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.PaymentKind;
import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BetDataService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.game.buy.DefaultBuyService;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BonusGameProcessHandlerDebitTest {

  @Mock
  private UserSessionService userSessionService;
  @Mock
  private DefaultBuyService defaultBuyService;
  @Mock
  private GrpcGoslotoAccrualClient accrualClient;
  @Mock
  private PaymentRulesService paymentRulesService;
  @Mock
  private AppProperties appProperties;
  @Mock
  private TransactionalOperations transactionalOperations;

  private TestHandler sut;

  @BeforeEach
  void setUp() {
    sut = new TestHandler(userSessionService, defaultBuyService, accrualClient, paymentRulesService, appProperties);
    when(accrualClient.transactionalOperations()).thenReturn(transactionalOperations);
    when(appProperties.getProductCode()).thenReturn("29300");
  }

  @Test
  void executeDebit_bonusPayment_usesRawPrizeAndSkipsRuleIdsWhenDirectDebitExists() {
    UserSession session = buildSession(PaymentKind.BONUS.name(), null);
    PaymentRuleEntity paymentRule = buildPaymentRule();
    when(paymentRulesService.getRulesByMnemonic(eq("SWEETS_CARNIVAL"))).thenReturn(Flux.just(paymentRule));
    when(transactionalOperations.debit(any(TransactionalDebitRequestDto.class))).thenReturn(Mono.just(new RewardResponseDto()));

    StepVerifier.create(sut.callExecuteDebit(session, 60, true, "79299115035"))
      .expectNextCount(1)
      .verifyComplete();

    ArgumentCaptor<TransactionalDebitRequestDto> captor = ArgumentCaptor.forClass(TransactionalDebitRequestDto.class);
    verify(transactionalOperations).debit(captor.capture());
    TransactionalDebitRequestDto request = captor.getValue();

    assertThat(request.getDebit()).isNotNull();
    assertThat(request.getDebit().getValue()).isEqualTo(60L);
    assertThat(request.getRewardRuleIds()).isNull();
    assertThat(request.getTransactionDetails().get("price")).isEqualTo("60");
    assertThat(request.getTransactionDetails().get("payment_kind")).isEqualTo(PaymentKind.BONUS.name());
  }

  @Test
  void executeDebit_currencyPayment_keepsRuleIdsAlongsideDirectDebit() {
    UserSession session = buildSession(PaymentKind.CURRENCY.name(), "RUB");
    PaymentRuleEntity paymentRule = buildPaymentRule();
    when(paymentRulesService.getRulesByMnemonic(eq("SWEETS_CARNIVAL"))).thenReturn(Flux.just(paymentRule));
    when(transactionalOperations.debit(any(TransactionalDebitRequestDto.class))).thenReturn(Mono.just(new RewardResponseDto()));

    StepVerifier.create(sut.callExecuteDebit(session, 60, true, "79299115035"))
      .expectNextCount(1)
      .verifyComplete();

    ArgumentCaptor<TransactionalDebitRequestDto> captor = ArgumentCaptor.forClass(TransactionalDebitRequestDto.class);
    verify(transactionalOperations).debit(captor.capture());
    TransactionalDebitRequestDto request = captor.getValue();

    assertThat(request.getDebit()).isNotNull();
    assertThat(request.getDebit().getValue()).isEqualTo(60L);
    assertThat(request.getRewardRuleIds()).containsExactly(1001, 1002);
    assertThat(request.getTransactionDetails().get("payment_kind")).isEqualTo(PaymentKind.CURRENCY.name());
    assertThat(request.getTransactionDetails().get("payment_id")).isEqualTo("RUB");
  }

  private static UserSession buildSession(String paymentKind, String paymentId) {
    return UserSession.builder()
      .uuid(UUID.randomUUID())
      .userId(101L)
      .gameType("SWEETS_CARNIVAL")
      .paymentKind(paymentKind)
      .paymentId(paymentId)
      .bet(BetDataService.toJsonBetData(1, 120, 0))
      .build();
  }

  private static PaymentRuleEntity buildPaymentRule() {
    return PaymentRuleEntity.builder()
      .mode(1)
      .paymentValue("120")
      .winRewardRuleIds(List.of(1001L, 1002L))
      .build();
  }

  private static class TestHandler extends AbstractBonusGameProcessHandler {

    private TestHandler(UserSessionService userSessionService,
                        DefaultBuyService defaultBuyService,
                        GrpcGoslotoAccrualClient accrualClient,
                        PaymentRulesService paymentRulesService,
                        AppProperties appProperties) {
      super(userSessionService, defaultBuyService, accrualClient, paymentRulesService, appProperties);
    }

    @Override
    public boolean supportedGame(BonusGameType game) {
      return false;
    }

    @Override
    public Mono<GameCompleteResult> completeBonusGame(UserSession userSession,
                                                      Boolean isWin,
                                                      int score,
                                                      int avscore,
                                                      String mobile) {
      return Mono.empty();
    }

    Mono<RewardResponseDto> callExecuteDebit(UserSession session, int prizeSum, Boolean isWin, String mobile) {
      return executeDebit(session, prizeSum, isWin, mobile);
    }
  }
}
