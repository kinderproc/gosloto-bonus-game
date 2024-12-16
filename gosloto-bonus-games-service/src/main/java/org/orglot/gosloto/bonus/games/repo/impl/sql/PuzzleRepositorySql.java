package org.orglot.gosloto.bonus.games.repo.impl.sql;

public class PuzzleRepositorySql {
    public static final String SAVE = """
            insert into puzzle 
            (game_type, url)
            values
            (:game_type, :url)
            """;

    public static final String FIND_BY_ID = """
            select * from puzzle where id = :id 
            """;

    public static final String FIND_ALL = """
            select * from puzzle
            """;

    public static final String FIND_ALL_BY_USER_ID = """
            select p.*, up.collected_count, up.collected
            FROM puzzle p
            LEFT JOIN users_puzzle up ON up.puzzle_id = p.id AND up.user_id = :user_id
            """;
}
