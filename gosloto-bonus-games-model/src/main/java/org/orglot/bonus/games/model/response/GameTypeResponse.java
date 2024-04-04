package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Информация о типе игры
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameTypeResponse {
    /**
     * Наименование игры
     */
    private String gameName;
    /**
     * Код игры
     */
    private Integer code;
}
