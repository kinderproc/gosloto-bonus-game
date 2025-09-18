package org.orglot.gosloto.bonus.games.repo;

import org.orglot.bonus.games.model.response.Consumable;
import reactor.core.publisher.Flux;

public interface ConsumableRepository {

    /**
     * Получение расходников
     *
     * @param userId    идентификатор пользователя
     * @param gameType  тип игры
     * @return список расходников
     */
    Flux<Consumable> findConsumables(long userId, String gameType);
}
