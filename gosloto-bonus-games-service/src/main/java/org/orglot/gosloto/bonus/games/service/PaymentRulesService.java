package org.orglot.gosloto.bonus.games.service;

import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PaymentRulesService {

    /**
     * Получение списка всех правил, привязанных к конкретной игре
     *
     * @param mnemonic мнемоника игры
     * @return Flux<PaymentRuleEntity>
     */
    Flux<PaymentRuleEntity> getRulesByMnemonic(String mnemonic);

    /**
     * Получение правила оплаты по уникальному ключу.
     *
     * @param mnemonic мнемоника игры
     * @param mode номер режима
     * @param paymentValue количество списываемого виртуального актива
     * @return Mono<PaymentRuleEntity>
     */
    Mono<PaymentRuleEntity> getRuleByMnemonicModeAndPaymentValue(String mnemonic, Integer mode, String paymentValue);

    /**
     * Обновление набора правил для игры
     *
     * @param mnemonic мнемоника игры
     * @param rules список новых правил
     * @return Mono<Void>
     */
    Mono<Void> updateRules(String mnemonic, List<PaymentRuleEntity> rules);

}
