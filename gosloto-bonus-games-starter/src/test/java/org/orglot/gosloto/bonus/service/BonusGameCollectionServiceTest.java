package org.orglot.gosloto.bonus.service;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.repo.PuzzleItemRepository;
import org.orglot.gosloto.bonus.games.repo.PuzzleRepository;
import org.orglot.gosloto.bonus.games.service.BonusGameCollectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = BonusGameCollectionService.class)
public class BonusGameCollectionServiceTest {
    @Autowired
    BonusGameCollectionService bonusGameCollectionService;
    @MockBean
    PuzzleRepository puzzleRepository;
    @MockBean
    PuzzleItemRepository puzzleItemRepository;

    @Test
    public void getUserCollectionTest() {
        Mockito.when(puzzleRepository.findAll())
                .thenReturn(List.of(new Puzzle(1L, Game.SWEETS_CARNIVAL, "url1"),
                        new Puzzle(2L, Game.SWEETS_CARNIVAL, "url2"),
                        new Puzzle(3L, Game.SWEETS_CARNIVAL, "url3")));

        Mockito.when(puzzleItemRepository.findAllByUserCompleted(Mockito.anyLong()))
                .thenReturn(List.of(new PuzzleItemWithSessionCreateDate("1_1", 1L, "itemUrl1", new Date()),
                        new PuzzleItemWithSessionCreateDate("1_2", 1L, "itemUrl2", new Date()),
                        new PuzzleItemWithSessionCreateDate("2_1", 2L, "itemUrl3", new Date())));

        var collection = bonusGameCollectionService.getUserCollection(1L);
        assertEquals(Game.SWEETS_CARNIVAL.name(), collection.get(0).getGameType());
        assertEquals(3, collection.size());
        assertEquals(2, collection.get(0).getPuzzleItems().size());
        assertEquals(1, collection.get(1).getPuzzleItems().size());
    }
}
