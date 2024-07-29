package org.orglot.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@AllArgsConstructor
@Getter
public enum BonusGameType {
    SWEETS_CARNIVAL("Карнавал сладостей", true, BonusGameSpecType.INSTANT),
    LUCKY_CHARGE("Заряд удачи", true, BonusGameSpecType.INSTANT),
    TREASURE_ISLAND("Остров сокровищ", false, BonusGameSpecType.STEP),
    MINESWEEPER("Сапер", true, BonusGameSpecType.SKILL),
    SUPERKUZMICH("Кузьмич", true, BonusGameSpecType.INSTANT),
    PLINKO("Плинко", true, BonusGameSpecType.INSTANT),
    SNAKE("Змейка", true, BonusGameSpecType.SKILL),
    JUMPERKUZMICH("Плинко", true, BonusGameSpecType.INSTANT),
    SCRATCHES("SCRATCHES", true, BonusGameSpecType.INSTANT),
    AEROHOCKEY("AEROHOCKEY", true, BonusGameSpecType.SKILL),
    PINBALL("PINBALL", true, BonusGameSpecType.SKILL);

    private String name;
    private boolean isActive;
    private BonusGameSpecType type;

}
