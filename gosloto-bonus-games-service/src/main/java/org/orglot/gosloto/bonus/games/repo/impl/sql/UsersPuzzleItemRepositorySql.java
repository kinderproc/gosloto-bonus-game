package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class UsersPuzzleItemRepositorySql {

  public static final String SAVE = """
      INSERT INTO "bonus-games".users_puzzle_items
      (puzzle_id, user_id, puzzle_item_id)
      VALUES(:puzzle_id, :user_id, :puzzle_item_id)
      """;

  public static final String DELETE = """
      DELETE FROM "bonus-games".users_puzzle_items
      WHERE puzzle_id = :puzzle_id and user_id = :user_id;
      """;

  public static final String GET_USER_PUZZLE_ITEMS = """
      SELECT upi.user_id, upi.puzzle_id, upi.puzzle_item_id
           FROM "bonus-games".users_puzzle_items upi
           WHERE
               upi.user_id = :user_id
               AND upi.puzzle_id = :puzzle_id
      """;

  public static final String GET_ALL_USER_PUZZLE_ITEMS = """
      SELECT upi.user_id, upi.puzzle_id, upi.puzzle_item_id
           FROM "bonus-games".users_puzzle_items upi
           WHERE
               upi.user_id = :user_id
      """;
}
