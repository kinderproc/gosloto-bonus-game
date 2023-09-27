package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class ScalePositionRepositorySql {
    public static final String findByGameType = """
            select * from scale_positions where game_type = :game_type 
            """;

    public static final String findById = """
            select * from scale_positions where id = :id
            """;

    public static final String save = """
            insert into scale_positions 
            (game_type, price, scale)
            values
            (:game_type, :price, :scale)
            """;

    public static final String findByPuzzleItemId = """
            select * from scale_positions where id = (select scale_position_id from puzzle_items where puzzle_item_id = :puzzle_item_id)
            """;
}
