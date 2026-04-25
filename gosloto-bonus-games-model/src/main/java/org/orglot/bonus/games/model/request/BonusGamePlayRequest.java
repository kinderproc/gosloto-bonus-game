package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

import java.util.List;
import java.util.UUID;

/**
 * Информация для запуска игры бонусной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamePlayRequest {
    /**
     * Идентификатор пользователя
     */
    private long userId;
    /**
     * Идентификатор сессии
     */
    @NonNull
    private UUID sessionUUID;
    /**
     * Номер игрового режима
     */
    private Integer modeNumber;
    /**
     * Номер шага визуализации
     */
    private Integer step;
    /**
     * Выбранное число
     */
    private Integer number;
    /**
     * Баркоды билетов
     */
    private List<String> barcodes;
    /**
     * Телефон пользователя
     */
    private String mobile;
}
