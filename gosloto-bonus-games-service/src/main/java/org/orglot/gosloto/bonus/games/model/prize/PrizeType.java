package org.orglot.gosloto.bonus.games.model.prize;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Тип приза, который может выиграть пользователь
 */
@RequiredArgsConstructor
@Getter
public enum PrizeType {
    /**
     * Бонусные баллы
     */
    BONUS,
    /**
     * Элемент пазла
     */
    RANDOM_PUZZLE_ITEM_NOT_USED,
    /**
     * Без выигрыша
     */
    EMPTY
}
