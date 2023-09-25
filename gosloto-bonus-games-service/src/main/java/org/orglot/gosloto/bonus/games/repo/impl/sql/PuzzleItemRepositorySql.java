package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleItemRepositorySql {
    public static final String findAllByUserCompleted = """
            select pi.*, us.create_date as session_create_date
            from users_sessions us
                     left join puzzle_items pi on us.puzzle_item_id = pi.puzzle_item_id
            where us.user_id = :user_id
              and us.session_state = :session_state
            """;
}
