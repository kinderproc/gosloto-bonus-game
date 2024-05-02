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
}
