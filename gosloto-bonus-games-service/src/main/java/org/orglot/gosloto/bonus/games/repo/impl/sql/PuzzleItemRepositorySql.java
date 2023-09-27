package org.orglot.gosloto.bonus.games.repo.impl.sql;

public class PuzzleItemRepositorySql {
    public static final String save = """
            insert into puzzle_items (scale_position_id, puzzle_item_id, puzzle_id, url) values 
            (:scale_position_id, :puzzle_item_id, :puzzle_id, :url)
            """;
}
