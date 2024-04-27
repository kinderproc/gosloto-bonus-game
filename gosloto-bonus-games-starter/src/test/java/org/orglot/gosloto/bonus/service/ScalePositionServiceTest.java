package org.orglot.gosloto.bonus.service;

import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.service.PuzzleItemService;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;

@EnableConfigurationProperties(value = GameConfigProperties.class)
@SpringBootTest(classes = {ScalePositionService.class, PuzzleItemService.class})
public class ScalePositionServiceTest {

}
