package org.orglot.gosloto.bonus.games.repo.impl.sql;

public class PuzzleRepositorySql {
    public static final String save = """
            insert into puzzle 
            (game_type, url)
            values
            (:game_type, :url)
            """;

    public static final String findById = """
            select * from puzzle where id = :id 
            """;

    public static final String findByIds = """
            select * from puzzle where id in (:ids)
            """;
    public static String findAll = """
            select * from puzzle
            """;
}
