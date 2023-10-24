package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleItemRepositorySql {
    public static final String findAllByUserCompleted = """
            select pi.*, us.create_date as session_create_date
            from users_sessions us
                     left join puzzle_items pi on us.puzzle_item_id = pi.puzzle_item_id
            where us.user_id = :user_id
              and us.session_state in (:session_state)
            """;

    public static final String findAllPuzzleWithOtherBonusTables = """
            select pi.puzzle_item_id as puzzle_item_id, pi.url as url, us.create_date as session_create_date, 
            us.session_state as session_state, user_id, p.id as puzzle_id
            from users_sessions us
                     left join puzzle_items pi on us.puzzle_item_id = pi.puzzle_item_id
                     right join puzzle p on p.id = pi.puzzle_id
            """;

    public static final String save = """
            insert into puzzle_items (puzzle_item_id, puzzle_id, url) values 
            (:puzzle_item_id, :puzzle_id, :url)
            """;

    public static final String findAllByUserNotCompleted = """
            select pi.*, count(pi.id) OVER (PARTITION BY pi.puzzle_id) as item_count
            from puzzle_items pi left join puzzle p on pi.puzzle_id = p.id
            where p.game_type = :game_type and not exists(
                    select se.*
                    from users_sessions se
                    where pi.puzzle_item_id = se.puzzle_item_id
                      and se.user_id = :user_id)
            order by item_count asc limit :limit
            """;

    public static final String findById = """
            select * from puzzle_items where puzzle_item_id = :puzzle_item_id
            """;
}
