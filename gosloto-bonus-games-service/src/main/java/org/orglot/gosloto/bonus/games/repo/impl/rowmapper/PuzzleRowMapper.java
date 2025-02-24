package org.orglot.gosloto.bonus.games.repo.impl.rowmapper;

import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.model.Puzzle;

import java.util.function.BiFunction;

public class PuzzleRowMapper {

    public static final BiFunction<Row, RowMetadata, Puzzle> MAPPING_FUNCTION = (row, rowMetaData) ->
        Puzzle.builder()
            .id(row.get("id", Long.class))
            .gameType(BonusGameType.valueOf(row.get("game_type", String.class)))
            .url(row.get("url", String.class))
            .name(row.get("name", String.class))
            .url(row.get("url", String.class))
            .rarity(row.get("rarity", String.class))
            .type(row.get("type", String.class))
            .prize(row.get("prize", Integer.class))
            .collected(row.get("collected_count", Integer.class))
            .status(row.get("collected", Boolean.class))
            .build();

}
