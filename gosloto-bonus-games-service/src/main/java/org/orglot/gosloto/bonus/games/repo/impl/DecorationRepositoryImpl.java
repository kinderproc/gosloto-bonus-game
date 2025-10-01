package org.orglot.gosloto.bonus.games.repo.impl;

import lombok.RequiredArgsConstructor;
import org.orglot.gosloto.bonus.games.repo.DecorationRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
@RequiredArgsConstructor
public class DecorationRepositoryImpl implements DecorationRepository {

    private static final String GET_ALL_SUBTYPES_SQL = """
        select id, subtype, name
        from outfits.decorations_config
      """;

    private final DatabaseClient db;

    public Flux<DecorationRow> loadAll() {
        return db.sql(GET_ALL_SUBTYPES_SQL)
                .map((row, meta) -> new DecorationRow(
                        row.get("id", Long.class),
                        row.get("subtype", String.class),
                        row.get("name", String.class)
                ))
                .all();
    }

    public record DecorationRow(Long id, String subtype, String name) {

    }
}
