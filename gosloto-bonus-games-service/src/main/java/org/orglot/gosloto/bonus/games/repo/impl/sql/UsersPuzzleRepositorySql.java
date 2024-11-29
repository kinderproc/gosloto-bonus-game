package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class UsersPuzzleRepositorySql {
  public static final String SAVE = """
                         INSERT INTO users_puzzle
                         (puzzle_id, user_id, collected_count, collected, exchange_date)
                         VALUES(:puzzle_id, :user_id, :collected_count, :collected, :exchange_date);
            """;

  public static final String UPDATE_COLLECTED_STATUS_TRUE = """
                          UPDATE users_puzzle
                          SET collected = true
                          WHERE user_id = :user_id and puzzle_id = :puzzle_id;
            """;

  public static final String EXIST = """
                    SELECT *
                    FROM "bonus-games".users_puzzle
                    where user_id = :user_id and puzzle_id = :puzzle_id limit 1;
            """;
}
