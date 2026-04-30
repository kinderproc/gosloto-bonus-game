package org.orglot.gosloto.bonus.games.repo.impl;

import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import lombok.RequiredArgsConstructor;
import org.orglot.gosloto.bonus.games.model.PaymentRuleEntity;
import org.orglot.gosloto.bonus.games.repo.PaymentRulesRepository;
import org.orglot.gosloto.bonus.games.repo.impl.sql.PaymentRulesSql;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;

@Repository
@RequiredArgsConstructor
public class PaymentRulesRepositoryImpl implements PaymentRulesRepository {

  private static final BiFunction<Row, RowMetadata, PaymentRuleEntity> PAYMENT_RULE_MAPPER = (row, meta) -> {
    Long[] visualizationIds = row.get("visualization_reward_rule_ids", Long[].class);
    return PaymentRuleEntity.builder()
        .paymentId(row.get("payment_id", String.class))
        .mode(row.get("mode", Integer.class))
        .paymentKind(row.get("payment_kind", String.class))
        .paymentValue(row.get("payment_value", String.class))
        .winRewardRuleIds(List.of((Long[]) Objects.requireNonNull(row.get("win_reward_rule_ids"))))
        .loseRewardRuleIds(List.of((Long[]) Objects.requireNonNull(row.get("lose_reward_rule_ids"))))
        .visualizations(row.get("visualizations", Boolean.class))
        .visualisationRewardRuleIds(visualizationIds == null ? List.of() : Arrays.asList(visualizationIds))
        .build();
  };

  private final DatabaseClient databaseClient;

  @Override
  public Flux<PaymentRuleEntity> findAllByMnemonic(String mnemonic) {
    return databaseClient.sql(PaymentRulesSql.FIND_ALL_BY_MNEMONIC)
        .bind("mnemonic", mnemonic)
        .map(PAYMENT_RULE_MAPPER)
        .all();
  }

  @Override
  public Mono<PaymentRuleEntity> findByMnemonicModeAndPaymentValue(String mnemonic, Integer mode, String paymentValue) {
    return databaseClient.sql(PaymentRulesSql.FIND_BY_MNEMONIC_MODE_AND_PAYMENT_VALUE)
        .bind("mnemonic", mnemonic)
        .bind("mode", mode)
        .bind("payment_value", paymentValue)
        .map(PAYMENT_RULE_MAPPER)
        .one();
  }

  @Override
  @Transactional
  public Mono<Void> deleteAndSaveAll(String mnemonic, List<PaymentRuleEntity> rules) {
    return databaseClient.sql(PaymentRulesSql.DELETE_BY_MNEMONIC)
        .bind("mnemonic", mnemonic)
        .fetch()
        .rowsUpdated()
        .thenMany(Flux.fromIterable(rules))
        .flatMap(rule -> databaseClient.sql(PaymentRulesSql.INSERT_PAYMENT_RULE)
            .bind("mnemonic", mnemonic)
            .bind("game_type", mnemonic)
            .bind("payment_id", rule.getPaymentId() != null ? rule.getPaymentId() : "")
            .bind("mode", rule.getMode())
            .bind("payment_kind", rule.getPaymentKind())
            .bind("payment_value", rule.getPaymentValue())
            .bind("win_ids", rule.getWinRewardRuleIds().toArray(new Long[0]))
            .bind("lose_ids", rule.getLoseRewardRuleIds().toArray(new Long[0]))
            .then())
        .then();
  }

}
