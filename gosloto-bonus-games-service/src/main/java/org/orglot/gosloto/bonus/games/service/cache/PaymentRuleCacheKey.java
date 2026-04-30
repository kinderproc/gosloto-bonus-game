package org.orglot.gosloto.bonus.games.service.cache;

public record PaymentRuleCacheKey(String mnemonic, Integer mode, String paymentValue) {
}
