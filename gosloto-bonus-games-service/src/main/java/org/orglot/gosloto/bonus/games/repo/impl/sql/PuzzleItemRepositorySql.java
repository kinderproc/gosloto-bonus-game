package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleItemRepositorySql {
    public static final String FIND_ALL_BY_USER_COMPLETED = """
            select pi.*, us.create_date as session_create_date
            from users_sessions us
                     left join puzzle_items pi on us.puzzle_item_id = pi.id
            where us.user_id = :user_id
              and us.session_state in (:session_state)
            """;

    public static final String SAVE = """
            insert into puzzle_items (puzzle_item_id, puzzle_id, url) values 
            (:puzzle_item_id, :puzzle_id, :url)
            """;

    public static final String FIND_ALL_BY_USER_NOT_COMPLETED = """
        SELECT pi.*, up.*
        FROM puzzle_items pi
        LEFT JOIN users_sessions se ON pi.id = se.puzzle_item_id AND se.user_id = :user_id
        LEFT JOIN puzzle p ON pi.puzzle_id = p.id
        LEFT JOIN users_puzzle up on up.puzzle_id  = pi.puzzle_id
        WHERE se.puzzle_item_id IS null and (up.collected = false or up.collected is null)
        """;

    public static final String IS_PUZZLE_ITEMS_COLLECTED_BY_USER_ID_AND_PUZZLE_ID = """
        select
          (select count(*) from users_sessions us
              inner join puzzle_items pi on pi.id = us.puzzle_item_id
            where
              us.user_id = :user_id
              and us.puzzle_item_id is not null
              and pi.puzzle_id = :puzzle_id
              and (
                not exists(
                  select up.exchange_date from users_puzzle up
                  where up.puzzle_id = :puzzle_id and up.user_id = :user_id
                  limit 1
                )
                or us.complete_date > (
                  select up.exchange_date from users_puzzle up
                  where up.puzzle_id = :puzzle_id and up.user_id = :user_id
                  limit 1
                )
              )
          ) = (
            select count(*)
            from puzzle_items pi1
            where pi1.puzzle_id = :puzzle_id
          )
        """;
    
}
