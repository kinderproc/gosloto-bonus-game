package org.orglot.bonus.games.model.response;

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
     * Попытка сыграть в призовую игру
     */
    ATTEMPT_AT_THE_PRIZE_GAME,
    /**
     * Без выигрыша
     */
    EMPTY
}
