package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.repo.DecorationRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.PostConstruct;

/**
 * Кэш для декораций, нужен, чтобы заполнять данные по элементам,
 * возвращаемым, в качестве наград
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DecorationNameResolver {

    private final DecorationRepository repo;
    private volatile Map<Long, String> byId = Map.of();
    private volatile Map<String, String> bySubtype = Map.of();

    /**
     * Инициализация кэша на старте
     */
    @PostConstruct
    public void init() {
        var rows = repo.loadAll().collectList().block();
        if (rows == null) rows = List.of();

        var idMap = new HashMap<Long, String>(rows.size());
        var subtypeMap = new HashMap<String, String>(rows.size());

        for (var r : rows) {
            if (r.id() != null && r.name() != null) idMap.put(r.id(), r.name());
            if (r.subtype() != null && r.name() != null) subtypeMap.put(r.subtype(), r.name());
        }

        byId = Collections.unmodifiableMap(idMap);
        bySubtype = Collections.unmodifiableMap(subtypeMap);

        log.info("DecorationNameResolver: cached {} rows (byId={}, bySubtype={})",
                rows.size(), byId.size(), bySubtype.size());
    }

    /**
     * Возвращает имя элемента декора по идентификатору
     *
     * @param   id   идентификатор элемента декора
     * @return  имя элемента
     */
    public String resolve(long id) {
        return byId.get(id);
    }

    /**
     * Возвращает имя элемента декора по подтипу
     *
     * @param   subtype   подтип элемента декора
     * @return  имя элемента
     */
    public String resolve(String subtype) {
        return bySubtype.get(subtype);
    }
}
