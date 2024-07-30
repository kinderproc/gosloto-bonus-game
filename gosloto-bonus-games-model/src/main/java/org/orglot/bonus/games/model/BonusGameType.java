package org.orglot.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@AllArgsConstructor
@Getter
public enum BonusGameType {
    SWEETS_CARNIVAL("Карнавал сладостей", BonusGameSpecType.INSTANT),
    LUCKY_CHARGE("Заряд удачи", BonusGameSpecType.INSTANT),
    TREASURE_ISLAND("Остров сокровищ", BonusGameSpecType.STEP),
    MINESWEEPER("Сапер", BonusGameSpecType.SKILL),
    SUPERKUZMICH("Кузьмич", BonusGameSpecType.INSTANT),
    PLINKO("Плинко", BonusGameSpecType.INSTANT),
    SNAKE("Змейка", BonusGameSpecType.SKILL),
    JUMPERKUZMICH("Плинко", BonusGameSpecType.INSTANT),
    SCRATCHES("SCRATCHES", BonusGameSpecType.INSTANT),
    AEROHOCKEY("AEROHOCKEY", BonusGameSpecType.SKILL),
    PINBALL("PINBALL", BonusGameSpecType.SKILL);

    private String name;
    private BonusGameSpecType type;

}
