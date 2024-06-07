package org.orglot.gosloto.bonus.service;

import org.gosloto.ticket.client.TicketServiceClient;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequestRepoitory;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayPublisher;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizePublisher;
import org.orglot.gosloto.app.model.utils.SiteSettings;
import org.orglot.gosloto.bonus.client.BonusServiceClient;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.prize.Range;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeCalculationProperties;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserSessionRedisRepository;
import org.orglot.gosloto.bonus.games.service.BonusGameCollectionService;
import org.orglot.gosloto.bonus.games.service.ModeGameConfigService;
import org.orglot.gosloto.bonus.games.service.PrizeService;
import org.orglot.gosloto.bonus.games.service.PurchaseService;
import org.orglot.gosloto.bonus.games.service.PuzzleItemService;
import org.orglot.gosloto.bonus.games.service.ReactiveBonusGameServiceImpl;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.UserSessionService;
import org.orglot.gosloto.components.log.LogRepository;
import org.orglot.gosloto.model.invoice.repository.InvoiceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@EnableConfigurationProperties(value = {GameConfigProperties.class, PrizeCalculationProperties.class})
@SpringBootTest(classes = {BonusGameCollectionService.class, ReactiveBonusGameServiceImpl.class, PuzzleItemService.class,
        GameConfigProperties.class, PrizeCalculationProperties.class, ScalePositionService.class, UserSessionService.class,
        PurchaseService.class, PrizeService.class, ModeGameConfigService.class})
public class BonusBonusGameConfigOrLastSessionCollectionServiceTestType {
    @Autowired
    BonusGameCollectionService bonusGameCollectionService;
    @Autowired
    ReactiveBonusGameServiceImpl reactiveBonusGameServiceImpl;
    @Autowired
    PurchaseService purchaseService;
    @Autowired
    PrizeService prizeService;
    @Autowired
    GameConfigProperties gameConfigProperties;
    @Autowired
    PrizeCalculationProperties prizeCalculationProperties;
    @Autowired
    ModeGameConfigService modeGameConfigService;
    @Autowired
    ScalePositionService scalePositionService;
    @MockBean
    PuzzleRepository puzzleRepository;
    @MockBean
    PuzzleItemRepository puzzleItemRepository;
    @MockBean
    UsersSessionsRepository usersSessionsRepository;
    @MockBean
    SiteSettings siteSettings;
    @MockBean
    ScalePositionRepository scalePositionRepository;
    @MockBean
    UserPuzzleItemRedisRepository userPuzzleItemRedisRepository;
    @MockBean
    InstantPlayRequestRepoitory instantPlayRequestRepoitory;
    @MockBean
    InstantPlayPublisher instantPlayPublisher;
    @MockBean
    TicketServiceClient ticketServiceClient;
    @MockBean
    TransferBonusGamePrizePublisher transferBonusGamePrizePublisher;
    @MockBean
    UserSessionRedisRepository userSessionRedisRepository;
    @MockBean
    InvoiceRepository invoiceRepository;
    @MockBean
    LogRepository logRepository;
    @MockBean
    BonusServiceClient bonusServiceClient;

    @Test
    public void getUserCollectionTest() {
        Mockito.when(puzzleRepository.findAll())
                .thenReturn(Mono.just(List.of(
                        new Puzzle(2L, BonusGameType.SWEETS_CARNIVAL, "url2"),
                        new Puzzle(1L, BonusGameType.SWEETS_CARNIVAL, "url1"),
                        new Puzzle(3L, BonusGameType.SWEETS_CARNIVAL, "url3"),
                        new Puzzle(4L, BonusGameType.SWEETS_CARNIVAL, "url4"))));

        Mockito.when(puzzleItemRepository.findAllByUserCompleted(Mockito.anyLong()))
                .thenReturn(Mono.just(List.of(new PuzzleItemWithSessionCreateDate("3_1", 3L, "itemUrl3",
                                new java.sql.Date(new Date().getTime())),
                        new PuzzleItemWithSessionCreateDate("2_1", 2L, "itemUrl1",
                                new java.sql.Date(new Date().getTime())),
                        new PuzzleItemWithSessionCreateDate("2_2", 2L, "itemUrl2",
                                new java.sql.Date(new Date().getTime())))));

        var collection = bonusGameCollectionService.getUserCollection(1L).block();
        assertEquals(BonusGameType.SWEETS_CARNIVAL.name(), collection.get(0).getGameType());
        assertEquals(4, collection.size());
        assertEquals(2, collection.get(0).getPuzzleItems().size());
        assertEquals(1, collection.get(1).getPuzzleItems().size());
        assertNull(collection.get(2).getPuzzleItems());
        assertNull(collection.get(3).getPuzzleItems());

        assertEquals(2L, collection.get(0).getPuzzleID());
        assertEquals(3L, collection.get(1).getPuzzleID());
        assertEquals(1L, collection.get(2).getPuzzleID());
        assertEquals(4L, collection.get(3).getPuzzleID());
    }

    @Test
    public void getBonusGameStates_MINESWEEPER() {
        var userId = 1L;
        String gameType = "MINESWEEPER";

        Mockito.when(usersSessionsRepository.findByUserIdAndGameTypeAndSessionStateNot(userId, gameType,
                List.of(SessionState.COMPLETED.name(), SessionState.EXPIRED.name()))).thenReturn(Mono.empty());
        Mockito.when(scalePositionRepository.findByGameTypeAndPrice(Mockito.any(), Mockito.anyInt()))
                .thenReturn(Mono.just(ScalePosition.builder().scale(Map.of()).build()));

        List<GameModeResponse> expectedResult = List.of(GameModeResponse.builder().modeNumber(1).description("режим1")
                        .priceAndScale(List.of(PriceAndScaleOfMode.builder().price(9).scale(Map.of()).build())).build(),
                GameModeResponse.builder().modeNumber(2).description("режим2")
                        .priceAndScale(List.of(PriceAndScaleOfMode.builder().price(27).scale(Map.of()).build())).build(),
                GameModeResponse.builder().modeNumber(3).description("режим3")
                        .priceAndScale(List.of(PriceAndScaleOfMode.builder().price(81).scale(Map.of()).build())).build());

        var gameConfig = new ModeTypeGameConfig(expectedResult, gameType);
        var result = reactiveBonusGameServiceImpl.getBonusGameConfigOrSessionUUID(gameType, userId).block();

        assertEquals(gameConfig.getModes(), result.getGameConfig().getModes());
    }

    @Test
    public void prizeCalculationProperties_hasIntervalEnd() {
        prizeCalculationProperties.getConfigs().forEach(config -> {
            List<Range> ranges = config.getRanges().stream().sorted(Comparator.comparing(Range::getIntervalBegin)).toList();
            ranges.stream().forEach(range -> assertNotNull(range.getIntervalBegin()));
        });

    }

}
