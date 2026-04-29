package org.orglot.gosloto.bonus.games.repo.impl.sql;

import lombok.experimental.UtilityClass;

@UtilityClass
public class PaymentRulesSql {

  public static final String FIND_ALL_BY_MNEMONIC = """
        SELECT id, exchange_id, mnemonic, game_type, payment_id, mode,
               payment_kind, payment_value, win_reward_rule_ids, lose_reward_rule_ids, visualizations, 
               visualization_reward_rule_ids
        FROM "bonus-games".payment_rules
        WHERE mnemonic = :mnemonic
        """;

  public static final String FIND_BY_MNEMONIC_MODE_AND_PAYMENT_VALUE = """
        SELECT id, exchange_id, mnemonic, game_type, payment_id, mode,
               payment_kind, payment_value, win_reward_rule_ids, lose_reward_rule_ids, visualizations,
               visualization_reward_rule_ids
        FROM "bonus-games".payment_rules
        WHERE mnemonic = :mnemonic
          AND mode = :mode
          AND payment_value = :payment_value
        """;

  public static final String DELETE_BY_MNEMONIC = """
        DELETE FROM "bonus-games".payment_rules
        WHERE mnemonic = :mnemonic
        """;

  public static final String INSERT_PAYMENT_RULE = """
        INSERT INTO "bonus-games".payment_rules
        (mnemonic, game_type, payment_id, mode, payment_kind, payment_value, win_reward_rule_ids, lose_reward_rule_ids)
        VALUES
        (:mnemonic, :game_type, :payment_id, :mode, :payment_kind, :payment_value, :win_ids, :lose_ids)
        """;
}
