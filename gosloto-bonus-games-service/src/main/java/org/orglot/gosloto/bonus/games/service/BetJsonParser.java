package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.Consumable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

import static org.orglot.gosloto.bonus.games.mapper.JsonMapper.MAPPER;

/**
 * Парсер json-а с состоянием сессии, для бонусных игр с gameSpec = session.
 * Данный тип игр в поле user_sessions.bet хранит информацию о деталях сессии и купленных расходниках (ресурсах).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BetJsonParser {

    private final TypeReference<List<Consumable>> CONSUMABLE_LIST = new TypeReference<>() {
    };

    /**
     * Вовзвращает список расподников
     *
     * @param bet строка с json-ом из user_sessions.bet
     * @return список расходников
     */
    public List<Consumable> parseConsumablesOrEmpty(String bet) {
        if (bet == null || bet.isBlank()) return List.of();
        try {
            JsonNode root = MAPPER.readTree(bet);

            JsonNode arr = root.isArray() ? root : root.path("consumables");
            if (arr.isMissingNode() || !arr.isArray() || arr.isEmpty()) return List.of();

            return MAPPER.convertValue(arr, CONSUMABLE_LIST);
        } catch (Exception e) {
            log.warn("Failed to parse consumables. bet='{}': {}", bet, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * Вовзвращает список расподников (реактивная версия)
     *
     * @param bet строка с json-ом из user_sessions.bet
     * @return список расходников
     */
    public Mono<List<Consumable>> parseConsumablesOrEmptyReactive(String bet) {
        if (bet == null || bet.isBlank()) {
            log.warn("Failed to parse consumables. Bet is empty.");
            return Mono.just(List.of());
        }

        return Mono.fromCallable(() -> parseConsumablesOrEmpty(bet))
            .subscribeOn(Schedulers.boundedElastic())
            .onErrorResume(e -> {
                log.warn("Failed to parse consumables. bet='{}': {}", bet, e.getMessage(), e);
                return Mono.just(List.of());
            });
    }

    /**
     * Возвращает значение числового поля
     *
     * @param bet строка с json-ом из user_sessions.bet
     * @param key имя поля
     * @return значение
     */
    public Integer parseIntegerOrEmpty(String bet, String key) {
        if (bet == null || bet.isBlank()) {
          return 0;
        }

        try {
            JsonNode root = MAPPER.readTree(bet);
            JsonNode mode = root.path(key);

            if (mode.isMissingNode() || mode.isNull()) {
              return 0;
            }

            return Integer.valueOf(mode.asText());
        } catch (Exception e) {
            log.error("Failed to parse {}. bet='{}': {}", key, bet, e.getMessage(), e);
            return 0;
        }
    }

  /**
   * Возвращает значение строкового поля
   *
   * @param bet строка с json-ом из user_sessions.bet
   * @param key имя поля
   * @return значение
   */
  public String parseStringOrEmpty(String bet, String key) {
    if (bet == null || bet.isBlank()) {
      return null;
    }

    try {
      JsonNode root = MAPPER.readTree(bet);
      JsonNode mode = root.path(key);

      if (mode.isMissingNode() || mode.isNull()) {
        return null;
      }

      return mode.asText();
    } catch (Exception e) {
      log.error("Failed to parse {}. bet='{}': {}", key, bet, e.getMessage(), e);
      return null;
    }
  }
}
