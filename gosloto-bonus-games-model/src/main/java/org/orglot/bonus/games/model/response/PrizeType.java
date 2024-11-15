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
     * Кастомная валюта
     */
    CURRENCY,
    /**
     * Рамки и аватарки
     */
    PROFILE_ELEMENTS,
    /**
     * Игрушки
     */
    TOYS,
    /**
     * Гирлянды
     */
    GARLAND,
    /**
     * Навершие
     */
    TOPPER,
    /**
     * Подароки
     */
    GIFT,
    /**
     * Окружение для елки
     */
    ENVIRONMENT,
    /**
     * Физические награды
     */
    PHYSICAL,
    /**
     * Без выигрыша
     */
    EMPTY
}
