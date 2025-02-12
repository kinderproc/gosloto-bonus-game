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
        SELECT pi.*, up.*, p.name as puzzle_name
        FROM puzzle_items pi
        LEFT JOIN users_sessions se ON pi.id = se.puzzle_item_id AND se.user_id = :user_id
        LEFT JOIN puzzle p ON pi.puzzle_id = p.id
        LEFT JOIN users_puzzle up on up.puzzle_id  = pi.puzzle_id
        WHERE se.puzzle_item_id IS null and (up.collected = false or up.collected is null)
        """;

    public static final String IS_PUZZLE_ITEMS_COLLECTED_BY_USER_ID_AND_PUZZLE_ID = """
        WITH exchange_date AS (
            SELECT up.exchange_date
            FROM users_puzzle up
            WHERE up.puzzle_id = :puzzle_id AND up.user_id = :user_id
            LIMIT 1
        ),
        count_sessions AS (
            SELECT COUNT(DISTINCT us.puzzle_item_id) AS session_count
            FROM users_sessions us
            INNER JOIN puzzle_items pi ON pi.id = us.puzzle_item_id
            LEFT JOIN exchange_date ed ON true
            WHERE us.user_id = :user_id
              AND us.puzzle_item_id IS NOT NULL
              AND pi.puzzle_id = :puzzle_id
              AND (
                  ed.exchange_date IS NULL
                  OR us.complete_date > ed.exchange_date
              )
        )
        SELECT session_count = (SELECT COUNT(*) FROM puzzle_items pi1 WHERE pi1.puzzle_id = :puzzle_id)
        FROM count_sessions;
        """;
    
}
