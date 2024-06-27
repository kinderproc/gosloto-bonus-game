package org.orglot.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@AllArgsConstructor
@Getter
public enum BonusGameType {
    SWEETS_CARNIVAL("Карнавал сладостей", 3, true),
    LUCKY_CHARGE("Заряд удачи", 4, true),
    TREASURE_ISLAND("Остров сокровищ", 5, false),
    MINESWEEPER("Сапер", 1, true),
    SUPERKUZMICH("Кузьмич", 2, true),
    PLINKO("Плинко", 6, true);

    private String name;
    private Integer code;
    private boolean isActive;

}
