package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class UsersPuzzleRepositorySql {
  public static final String SAVE = """
                         INSERT INTO users_puzzle
                         (puzzle_id, user_id, collected_count, collected, exchange_date)
                         VALUES(:puzzle_id, :user_id, :collected_count, :collected, :exchange_date)
            """;

  public static final String SAVE_OR_UPDATE_COLLECTED_TRUE = """
                  INSERT INTO "bonus-games".users_puzzle (puzzle_id, user_id, collected_count, collected)
                  VALUES (:puzzle_id, :user_id, 0, true)
                  ON CONFLICT (user_id, puzzle_id)
                  DO UPDATE SET collected = true
      """;

  public static final String UPDATE_COLLECTED_STATUS_TRUE = """
                          UPDATE users_puzzle
                          SET collected = true
                          WHERE user_id = :user_id and puzzle_id = :puzzle_id
            """;

  public static final String UPDATE_COLLECTED_STATUS_FALSE_AND_INCREMENT_COLLECTED_COUNT = """
                          UPDATE users_puzzle
                          SET collected = false, collected_count = collected_count + 1, exchange_date = now()
                          WHERE user_id = :user_id and puzzle_id = :puzzle_id
            """;

  public static final String SELECT_BY_PUZZLE_AND_USER = """
                    SELECT *
                    FROM "bonus-games".users_puzzle
                    where user_id = :user_id and puzzle_id = :puzzle_id limit 1
            """;

}
