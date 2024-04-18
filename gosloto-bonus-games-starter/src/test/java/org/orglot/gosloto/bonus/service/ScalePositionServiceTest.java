package org.orglot.gosloto.bonus.service;

import org.junit.jupiter.api.RepeatedTest;
import org.mockito.Mockito;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.model.ScalePosition;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.ScalePositionRepository;
import org.orglot.gosloto.bonus.games.repo.redis.UserPuzzleItemRedisRepository;
import org.orglot.gosloto.bonus.games.service.PuzzleItemService;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@EnableConfigurationProperties(value = GameConfigProperties.class)
@SpringBootTest(classes = {ScalePositionService.class, PuzzleItemService.class})
public class ScalePositionServiceTest {
    private final Map<Integer, List<Integer>> priceToPuzzleItems = new HashMap<>();

    @Autowired
    private PuzzleItemService puzzleItemService;
    @Autowired
    private ScalePositionService scalePositionService;
    @Autowired
    private GameConfigProperties gameConfigProperties;
    @MockBean
    private PuzzleItemRepository puzzleItemRepository;
    @MockBean
    private UserPuzzleItemRedisRepository redisRepository;
    @MockBean
    private ScalePositionRepository scalePositionRepository;

    @PostConstruct
    private void init() {
        gameConfigProperties.getNominal().forEach((key, value) -> priceToPuzzleItems.put(value, Arrays.stream(key.split("-"))
                .map(Integer::valueOf).collect(Collectors.toList())));
    }

    @RepeatedTest(value = 10)
    public void getItemsForScaleTest() {
        Mono<List<PuzzleItem>> mockPuzzles1 = Mono.just(List.of(new PuzzleItem("0_1", 0L, "url"),
                new PuzzleItem("0_7", 0L, "url"),
                new PuzzleItem("0_14", 0L, "url"),
                new PuzzleItem("0_2", 0L, "url")));

        Mono<List<PuzzleItem>> mockPuzzles2 = Mono.just(List.of(new PuzzleItem("0_1", 0L, "url"),
                new PuzzleItem("1_1", 1L, "url"),
                new PuzzleItem("2_1", 2L, "url"),
                new PuzzleItem("3_1", 3L, "url")));

        Mockito.when(puzzleItemRepository.findAllByUserNotUsed(Mockito.anyLong(), Mockito.any()))
                .thenReturn(mockPuzzles1)
                .thenReturn(mockPuzzles2);

        Mockito.when(scalePositionRepository.findByGameType(Game.SWEETS_CARNIVAL))
                .thenReturn(Mono.just(List.of(new ScalePosition(1, Game.SWEETS_CARNIVAL.name(), 3,
                        Map.of("3", "3", "5", "9", "10", "15")),
                        new ScalePosition(2, Game.SWEETS_CARNIVAL.name(), 9,
                                Map.of("3", "9", "5", "27", "10", "45")),
                        new ScalePosition(3, Game.SWEETS_CARNIVAL.name(), 30,
                                Map.of("3", "30", "5", "90", "10", "150")),
                        new ScalePosition(4, Game.SWEETS_CARNIVAL.name(), 90,
                                Map.of("3", "90", "5", "270", "10", "450"))
                )));

        // mockPuzzles1 Есть пазлы для всех номиналов
        var s = scalePositionService
                .getScalePositionsEnrichedPuzzleItem(Game.SWEETS_CARNIVAL.name(), 1L);
        // assertEquals(s.map(sp -> sp.getGameType()), Mono.just(Game.SWEETS_CARNIVAL.name()));
        // assertEquals(Mono.just(4), s.map(sp -> sp.getScalePositionWithPuzzleItemList()).map(list -> list.size()));
        // assertEquals(Mono.just(4), s.map(sp -> sp.getScalePositionWithPuzzleItemList())
        //         .flatMapMany(items -> Flux.fromIterable(items)).filter(item -> StringUtils.isNotBlank(item.getUrl())).collectList()
        //                 .map(list -> list.size()));

        // s.getScalePositionWithPuzzleItemList().forEach(item -> {
        //     assertTrue(priceToPuzzleItems.get(item.getPrice()).contains(Integer.valueOf(item.getPuzzleItemId().split("_")[1])));
        // });
        //
        // // mockPuzzles2 Есть пазлы подходящие только для одного номинала с id = 4
        // s = scalePositionService.getScalePositionsEnrichedPuzzleItem(Game.SWEETS_CARNIVAL.name(), 1L).block();
        // assertEquals(s.getGameType(), Game.SWEETS_CARNIVAL.name());
        // assertEquals(1, s.getScalePositionWithPuzzleItemList().size());
        // assertEquals(1, s.getScalePositionWithPuzzleItemList().stream()
        //         .filter(item -> StringUtils.isNotBlank(item.getUrl())).toList().size());
        //
        // assertEquals(4, s.getScalePositionWithPuzzleItemList().stream()
        //         .filter(item -> StringUtils.isNotBlank(item.getUrl())).findFirst().get().getNominalID());

    }
}
