package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class ScalePositionRepositorySql {
    public static final String FIND_BY_GAME_TYPE = """
            select * from scale_positions where game_type = :game_type 
            """;

    public static final String FIND_BY_ID = """
            select * from scale_positions where id = :id
            """;

    public static final String FIND_BY_GAME_TYPE_AND_PRICE = """
            select * from scale_positions where game_type = :game_type and price = :price
            """;

    public static final String SAVE = """
            insert into scale_positions 
            (game_type, price, scale)
            values
            (:game_type, :price, :scale)
            """;
}
