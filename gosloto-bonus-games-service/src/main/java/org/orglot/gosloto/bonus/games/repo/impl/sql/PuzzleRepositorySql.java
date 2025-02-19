package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class PuzzleRepositorySql {

    public static final String FIND_BY_ID = """
            select * from puzzle where id = :id
            """;

    public static final String FIND_ALL_BY_RARITY_COLLECTED = """
            select * from puzzle
            where rarity_id = (
               SELECT id FROM "bonus-games".puzzle_rarities
               where "type" = 'СOLLECTED'
               limit 1
               )
            """;
}
