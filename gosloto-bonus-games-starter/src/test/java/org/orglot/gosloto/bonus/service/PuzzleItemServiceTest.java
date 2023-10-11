package org.orglot.gosloto.bonus.service;

import org.junit.jupiter.api.RepeatedTest;
import org.mockito.Mockito;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.PuzzleItem;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.service.PuzzleItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = PuzzleItemService.class)
public class PuzzleItemServiceTest {

    @MockBean
    private PuzzleItemRepository puzzleItemRepository;
    @Autowired
    private PuzzleItemService puzzleItemService;

    @RepeatedTest(value = 10)
    public void getItemsForScaleTest() {
        List<PuzzleItem> mockPuzzles1 = List.of(new PuzzleItem("0_1", 0L, "url"),
                new PuzzleItem("0_2", 0L, "url"),
                new PuzzleItem("0_3", 0L, "url"),
                new PuzzleItem("0_4", 0L, "url"));

        List<PuzzleItem> mockPuzzles2 = List.of(new PuzzleItem("0_1", 0L, "url"),
                new PuzzleItem("1_1", 1L, "url"),
                new PuzzleItem("2_1", 2L, "url"),
                new PuzzleItem("3_1", 3L, "url"));

        List<PuzzleItem> mockPuzzles3 = List.of(
                new PuzzleItem("1_1", 1L, "url"),
                new PuzzleItem("2_1", 2L, "url"),
                new PuzzleItem("2_2", 2L, "url"),
                new PuzzleItem("2_3", 2L, "url"),
                new PuzzleItem("2_4", 2L, "url"),
                new PuzzleItem("2_5", 2L, "url"),
                new PuzzleItem("3_2", 3L, "url"),
                new PuzzleItem("3_3", 3L, "url"),
                new PuzzleItem("3_4", 3L, "url"),
                new PuzzleItem("4_1", 4L, "url"),
                new PuzzleItem("4_2", 4L, "url"),
                new PuzzleItem("4_3", 4L, "url"));

        Mockito.when(puzzleItemRepository.findAllByUserNotUsed(Mockito.anyLong(), Mockito.any()))
                .thenReturn(mockPuzzles1)
                .thenReturn(mockPuzzles1)
                .thenReturn(mockPuzzles2)
                .thenReturn(mockPuzzles2)
                .thenReturn(mockPuzzles3);

        // mockPuzzles1
        assertEquals(4, puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 4).size());
        assertEquals(3, puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 3).size());

        // mockPuzzles2
        assertEquals(4, puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 4).size());
        assertEquals(3, puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 3).size());

        // mockPuzzles3
        List<PuzzleItem> puzzleItems = puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 3);
        assertEquals(3, puzzleItems.size());
        assertEquals(1L, puzzleItems.get(0).getPuzzleId());
        assertEquals(2L, puzzleItems.get(1).getPuzzleId());
        assertEquals(3L, puzzleItems.get(2).getPuzzleId());

        puzzleItems = puzzleItemService.getItemsForScale(1L, Game.SWEETS_CARNIVAL, 4);
        assertEquals(4, puzzleItems.size());
        assertEquals(1L, puzzleItems.get(0).getPuzzleId());
        assertEquals(2L, puzzleItems.get(1).getPuzzleId());
        assertEquals(3L, puzzleItems.get(2).getPuzzleId());
        assertNotEquals(4L, puzzleItems.get(3).getPuzzleId());
        assertTrue(List.of(1L, 2L, 3L).contains(puzzleItems.get(3).getPuzzleId()));
    }

}
