package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleItemRepositorySql {
    public static final String FIND_ALL_BY_USER_COMPLETED = """
            select pi.*, us.create_date as session_create_date
            from users_sessions us
                     left join puzzle_items pi on us.puzzle_item_id = pi.puzzle_item_id
            where us.user_id = :user_id
              and us.session_state in (:session_state)
            """;

    public static final String SAVE = """
            insert into puzzle_items (puzzle_item_id, puzzle_id, url) values 
            (:puzzle_item_id, :puzzle_id, :url)
            """;

    public static final String FIND_ALL_BY_USER_WITH_GAME_NOT_COMPLETED = """
            select pi.*, count(pi.id) OVER (PARTITION BY pi.puzzle_id) as item_count
            from puzzle_items pi left join puzzle p on pi.puzzle_id = p.id
            where p.game_type = :game_type and not exists(
                    select se.*
                    from users_sessions se
                    where pi.puzzle_item_id = se.puzzle_item_id
                      and se.user_id = :user_id)
            order by item_count asc
            """;

    public static final String FIND_ALL_BY_USER_NOT_COMPLETED = """
            select pi.*, count(pi.id) OVER (PARTITION BY pi.puzzle_id) as item_count
            from puzzle_items pi left join puzzle p on pi.puzzle_id = p.id
            where not exists(
                    select se.*
                    from users_sessions se
                    where pi.puzzle_item_id = se.puzzle_item_id
                      and se.user_id = :user_id)
            order by item_count asc
            """;

    public static final String FIND_BY_ID = """
            select * from puzzle_items where puzzle_item_id = :puzzle_item_id
            """;
}
