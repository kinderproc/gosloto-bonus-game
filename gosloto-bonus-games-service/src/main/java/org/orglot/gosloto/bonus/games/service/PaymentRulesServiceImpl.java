package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.repo.PaymentRulesRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentRulesServiceImpl implements PaymentRulesService {

    private final PaymentRulesRepository paymentRulesRepository;

    @Override
    public Flux<PaymentRuleEntity> getRulesByMnemonic(String mnemonic) {
        return paymentRulesRepository.findAllByMnemonic(mnemonic);
    }

    @Override
    public Mono<Void> updateRules(String mnemonic, List<PaymentRuleEntity> rules) {
        return paymentRulesRepository.deleteAndSaveAll(mnemonic, rules);
    }

}
