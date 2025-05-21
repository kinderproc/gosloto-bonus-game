package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleRepositorySql {

    public static final String FIND_BY_ID = """
            select prize from puzzle where id = :id
            """;

}
