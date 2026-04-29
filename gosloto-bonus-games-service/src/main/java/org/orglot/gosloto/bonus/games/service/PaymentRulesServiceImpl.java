package org.orglot.gosloto.bonus.games.service;

import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.repo.PaymentRulesRepository;
import org.orglot.gosloto.bonus.games.service.cache.PaymentRuleCacheKey;
import org.orglot.gosloto.starter.cache.KeyValueCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
public class PaymentRulesServiceImpl implements PaymentRulesService {

    private final PaymentRulesRepository paymentRulesRepository;
    private final KeyValueCache<PaymentRuleCacheKey, PaymentRuleEntity> paymentRuleCache;

    public PaymentRulesServiceImpl(PaymentRulesRepository paymentRulesRepository,
                                   @Autowired @Qualifier("paymentRuleCache")
                                   KeyValueCache<PaymentRuleCacheKey, PaymentRuleEntity> paymentRuleCache) {
        this.paymentRulesRepository = paymentRulesRepository;
        this.paymentRuleCache = paymentRuleCache;
    }

    @Override
    public Flux<PaymentRuleEntity> getRulesByMnemonic(String mnemonic) {
        return paymentRulesRepository.findAllByMnemonic(mnemonic);
    }

    @Override
    public Mono<PaymentRuleEntity> getRuleByMnemonicModeAndPaymentValue(String mnemonic, Integer mode, String paymentValue) {
        var cacheKey = new PaymentRuleCacheKey(mnemonic, mode, paymentValue);
        return Mono.justOrEmpty(paymentRuleCache.get(cacheKey))
            .switchIfEmpty(paymentRulesRepository.findByMnemonicModeAndPaymentValue(mnemonic, mode, paymentValue)
                .doOnNext(rule -> paymentRuleCache.put(cacheKey, rule)));
    }

    @Override
    public Mono<Void> updateRules(String mnemonic, List<PaymentRuleEntity> rules) {
        return paymentRulesRepository.deleteAndSaveAll(mnemonic, rules)
            .doOnSuccess(unused -> paymentRuleCache.clear());
    }

}
