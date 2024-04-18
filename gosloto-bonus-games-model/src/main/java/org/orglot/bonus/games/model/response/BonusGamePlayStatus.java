package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

/**
 * Модель с информацией по статусу запуска бонусной игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGamePlayStatus {
    /**
     * Статус запуска
     */
    private PlayStatusResponse status;
    /**
     * Заполняется в случае наличии ошибки при оплате (PlayStatusResponse = ERROR)
     */
    private String error;
    /**
     * Сумма выигрыша
     */
    private Integer prize;
    /**
     * Идентификатор сессии
     */
    private UUID sessionUUID;
    /**
     * Выигрышные позиции
     */
    private Map<String, String> scale;

    public BonusGamePlayStatus(PlayStatusResponse status, String error) {
        this.status = status;
        this.error = error;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, UUID sessionUUID) {
        this.status = status;
        this.sessionUUID = sessionUUID;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, UUID sessionUUID, Map<String, String> scale) {
        this.status = status;
        this.sessionUUID = sessionUUID;
        this.scale = scale;
    }

    public BonusGamePlayStatus(PlayStatusResponse status, Integer prize, UUID sessionUUID) {
        this.status = status;
        this.prize = prize;
        this.sessionUUID = sessionUUID;
    }

    public static BonusGamePlayStatus empty() {
        return BonusGamePlayStatus.builder().build();
    }

}
