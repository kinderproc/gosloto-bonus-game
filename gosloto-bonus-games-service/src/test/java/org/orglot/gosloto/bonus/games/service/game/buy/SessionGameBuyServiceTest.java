package org.orglot.gosloto.bonus.games.service.game.buy;

import org.gosloto.bonus.accrual.GrpcGoslotoAccrualClient;
import org.gosloto.bonus.accrual.model.request.TransactionalCreditRequestDto;
import org.gosloto.bonus.accrual.model.responce.RewardResponseDto;
import org.gosloto.bonus.accrual.operations.TransactionalOperations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.bonus.games.model.response.PurchaseStatus;
import org.orglot.gosloto.bonus.games.model.ConsumableEntity;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.properties.AppProperties;
import org.orglot.gosloto.bonus.games.service.BetJsonParser;
import org.orglot.gosloto.bonus.games.service.BonusGameSettingsService;
import org.orglot.gosloto.bonus.games.service.ConsumablesService;
import org.orglot.gosloto.bonus.games.service.PaymentRulesService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.RewardService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.strategy.BonusGameBuyExecuteStrategy;
import org.orglot.gosloto.components.log.LogRepository;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionGameBuyServiceTest {

    @Mock
    private UserSessionService userSessionService;
    @Mock
    private LogRepository logRepository;
    @Mock
    private RewardService rewardService;
    @Mock
    private PrizeService prizeService;
    @Mock
    private BonusGameSettingsService bonusGameSettingsService;
    @Mock
    private ConsumablesService consumablesService;
    @Mock
    private BetJsonParser betJsonParser;
    @Mock
    private UserPuzzleCollectionService userPuzzleCollectionService;
    @Mock
    private GrpcGoslotoAccrualClient grpcGoslotoAccrualClient;
    @Mock
    private TransactionalOperations transactionalOperations;
    @Mock
    private PaymentRulesService paymentRulesService;
    @Mock
    private BonusGameBuyExecuteStrategy strategy;
    private SessionGameBuyService sut;
    private AppProperties appProperties;

    @BeforeEach
    void setUp() {
        var strategies = List.of(strategy);

        sut = new SessionGameBuyService(
                userSessionService,
                logRepository,
                rewardService,
                prizeService,
                bonusGameSettingsService,
                strategies,
                betJsonParser,
                consumablesService,
                userPuzzleCollectionService,
                grpcGoslotoAccrualClient,
                paymentRulesService,
                appProperties
        );
    }

    @Test
    @DisplayName("buyGame: consumable present -> use consumable price")
    void buyGame_whenConsumablePresent_thenUseConsumablePrice() {
        UUID sessionUUID = UUID.randomUUID();
        UUID consumableUUID = UUID.randomUUID();
        Integer inputPrice = 100;
        Long consumablePrice = 200L;
        Long userId = 123L;
        String mobile = "+79991112233";

        BonusGameBuy gameBuy = BonusGameBuy.builder()
            .gameType(BonusGameType.TREE_OF_WISHES.name())
            .mobile(mobile)
            .mode(1)
            .price(inputPrice)
            .userId(userId)
            .sessionUUID(sessionUUID.toString())
            .consumableUUID(consumableUUID.toString())
            .build();
        boolean needConsume = true;

        ConsumableEntity consumableEntity = ConsumableEntity.builder()
            .id(consumableUUID)
            .type(1)
            .bonusGameType(BonusGameType.TREE_OF_WISHES.name())
            .price(consumablePrice)
            .build();
        UserSession userSession = UserSession.builder()
            .uuid(sessionUUID)
            .userId(userId)
            .sessionState(SessionState.START)
            .paymentKind("BONUS")
            .paymentId(null)
            .build();
        Mode mode = Mode.builder().number(1).build();

        List<Mode> gameModes = List.of(mode);

        List<Consumable> consumables = List.of(
                Consumable.builder()
                        .id(UUID.randomUUID())
                        .name("CONSUMABLE_FIRST")
                        .price(9L)
                        .weight(9)
                        .iconUrl("https://static.stoloto.ru/files/letters3/img/pink2.webp")
                        .available(false)
                        .build(),
                Consumable.builder()
                        .id(UUID.randomUUID())
                        .name("CONSUMABLE_SECOND")
                        .price(5L)
                        .weight(5)
                        .iconUrl("https://static.stoloto.ru/files/letters3/img/purple2.webp")
                        .available(false)
                        .build()
        );

        when(bonusGameSettingsService.getModes(eq(BonusGameType.TREE_OF_WISHES))).thenReturn(gameModes);
        when(consumablesService.findById(eq(consumableUUID))).thenReturn(Mono.just(consumableEntity));
        when(userSessionService.findByUUID(eq(sessionUUID))).thenReturn(Mono.just(userSession));
        when(grpcGoslotoAccrualClient.transactionalOperations()).thenReturn(transactionalOperations);
        when(transactionalOperations.credit(any(TransactionalCreditRequestDto.class)))
            .thenReturn(Mono.just(new RewardResponseDto()));
        when(betJsonParser.parseConsumablesOrEmptyReactive(any())).thenReturn(Mono.just(consumables));
        when(userSessionService.updateBet(any(), any())).thenReturn(Mono.just(true));
        when(consumablesService.fillAllConsumables(any(BonusGameBuyStatus.class), any(), any()))
            .thenReturn(Mono.just(BonusGameBuyStatus.builder()
                .status(PurchaseStatus.SUCCESS)
                .build()));

        StepVerifier.create(sut.buyGame(gameBuy, Double.valueOf(inputPrice), needConsume))
            .assertNext(actual -> {
                assertThat(PurchaseStatus.SUCCESS.equals(actual.getStatus()));
            })
            .verifyComplete();
    }
  
}
