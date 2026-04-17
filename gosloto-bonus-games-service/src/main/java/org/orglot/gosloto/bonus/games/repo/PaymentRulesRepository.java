package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PaymentRulesRepository {

    /**
     * Получение всех правил оплаты для конкретной игры
     */
    Flux<PaymentRuleEntity> findAllByMnemonic(String mnemonic);

    /**
     * Замена всеъ правил для игры
     */
    Mono<Void> deleteAndSaveAll(String mnemonic, List<PaymentRuleEntity> rules);

}
