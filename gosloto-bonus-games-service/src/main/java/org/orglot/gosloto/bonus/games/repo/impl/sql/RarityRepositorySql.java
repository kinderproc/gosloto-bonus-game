package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class RarityRepositorySql {

  public static final String FIND_ALL_DISPLAY_TRUE = """
            select * from puzzle_rarities
            where display is true
            """;

  public static final String FIND_ALL = """
            select * from puzzle_rarities
            """;
}
