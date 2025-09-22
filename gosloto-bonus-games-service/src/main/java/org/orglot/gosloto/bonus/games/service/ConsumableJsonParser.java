package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.Consumable;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

import static org.orglot.gosloto.bonus.games.mapper.JsonMapper.MAPPER;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConsumableJsonParser {

    private static final TypeReference<List<Consumable>> CONSUMABLE_LIST = new TypeReference<>() {
    };

    public List<Consumable> parseOrEmpty(String bet) {
        if (bet == null || bet.isBlank()) {
            log.warn("Failed to parse consumables. Bet is empty.");
            return List.of();
        }

        try {
            return MAPPER.readValue(bet, CONSUMABLE_LIST);
        } catch (Exception e) {
            log.warn("Failed to parse consumables. bet='{}': {}", bet, e.getMessage(), e);
            return List.of();
        }
    }

    public List<Consumable> parseOrEmpty(UserSession session) {
        return parseOrEmpty(session.getBet());
    }

    public Mono<List<Consumable>> parseOrEmptyReactive(String bet) {
        if (bet == null || bet.isBlank()) {
            log.warn("Failed to parse consumables. Bet is empty.");
            return Mono.just(List.of());
        }

        return Mono.fromCallable(() -> MAPPER.readValue(bet, CONSUMABLE_LIST))
            .subscribeOn(Schedulers.boundedElastic())
            .onErrorResume(e -> {
                log.warn("Failed to parse consumables. bet='{}': {}", bet, e.getMessage(), e);
                return Mono.just(List.of());
            });
    }
}
