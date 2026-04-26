package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.config.RefreshBeanConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Redis операции для визуализации с призами под ячейками
 */
@Service
@Slf4j
public class VisualisationRedisService {

  private static final int SESSION_LOCK_TTL = 86400;
  private static final int TICKET_TTL = 86400;
  private static final int LAUNCH_LOCK_TTL = 600;
  private static final int DRAW_WIN_NUMBERS_TTL = 86400;

  private final ReactiveRedisTemplate<String, String> visualisationRedisTemplate;
  private final ObjectMapper objectMapper;

  public VisualisationRedisService(@Autowired @Qualifier("visualisationRedisTemplate")
                                   ReactiveRedisTemplate<String, String> reactiveRedisTemplate,
                                   ObjectMapper objectMapper) {
    this.visualisationRedisTemplate = reactiveRedisTemplate;
    this.objectMapper = objectMapper;
  }

  public Mono<Boolean> sessionLockExists(String sessionId, Long userId) {
    return visualisationRedisTemplate.hasKey(sessionLockKey(sessionId, userId));
  }

  public Mono<Void> setSessionLock(String sessionId, Long userId) {
    return visualisationRedisTemplate.opsForValue()
        .set(sessionLockKey(sessionId, userId), "1", Duration.ofSeconds(SESSION_LOCK_TTL))
        .then();
  }

  public Mono<Void> refreshSessionTTL(String sessionId, Long userId, List<String> barcodes) {
    var refreshProgressBars = visualisationRedisTemplate
        .keys("vg:sess:" + sessionId + ":progress_bar:*")
        .flatMap(key -> visualisationRedisTemplate.expire(key, Duration.ofSeconds(SESSION_LOCK_TTL)))
        .then();
    Mono<Void> refreshTickets = Flux.fromIterable(barcodes)
        .flatMap(bc -> visualisationRedisTemplate.expire(
            ticketKey(sessionId, userId, bc), Duration.ofSeconds(TICKET_TTL)))
        .then();
    return Mono.when(refreshProgressBars, refreshTickets);
  }

  public Mono<Void> cleanupSession(String sessionId, Long userId) {
    var delLock = visualisationRedisTemplate.delete(sessionLockKey(sessionId, userId));
    var delProgressBars = visualisationRedisTemplate
        .keys("vg:sess:" + sessionId + ":progress_bar:*")
        .collectList()
        .filter(keys -> !keys.isEmpty())
        .flatMap(keys -> visualisationRedisTemplate.delete(Flux.fromIterable(keys)))
        .then();
    var delTickets = visualisationRedisTemplate.keys(ticketPattern(sessionId, userId))
        .collectList()
        .filter(keys -> !keys.isEmpty())
        .flatMap(keys -> visualisationRedisTemplate.delete(Flux.fromIterable(keys)))
        .then();
    var delDrawSteps = visualisationRedisTemplate
        .keys("vg:sess:" + sessionId + ":draw:*")
        .collectList()
        .filter(keys -> !keys.isEmpty())
        .flatMap(keys -> visualisationRedisTemplate.delete(Flux.fromIterable(keys)))
        .then();
    return Mono.when(delLock, delProgressBars, delTickets, delDrawSteps);
  }

  public Mono<Boolean> launchLock(String gameType, Long userId) {
    var key = launchLockKey(gameType, userId);
    return visualisationRedisTemplate.opsForValue().increment(key)
        .flatMap(count -> {
          if (count > 1) {
            return Mono.just(false);
          }
          return visualisationRedisTemplate.expire(key, Duration.ofSeconds(LAUNCH_LOCK_TTL))
              .thenReturn(true);
        });
  }

  public Mono<Void> releaseLaunchLock(String gameType, Long userId) {
    return visualisationRedisTemplate.delete(launchLockKey(gameType, userId)).then();
  }

  public Mono<Void> initTicket(String sessionId, Long userId, TicketRedisData ticket) {
    var key = ticketKey(sessionId, userId, ticket.barCode());
    try {
      int[] selectedNumbers = ticket.selectedNumbers().length > 0 ? ticket.selectedNumbers() :
          new int[ticket.ticketNumbers().length];
      return visualisationRedisTemplate.opsForHash()
          .putAll(key, Map.of(
              "selected_numbers", objectMapper.writeValueAsString(selectedNumbers),
              "ticket_numbers", objectMapper.writeValueAsString(ticket.ticketNumbers()),
              "prize_numbers", objectMapper.writeValueAsString(ticket.prizeNumbers())
          ))
          .then(visualisationRedisTemplate.expire(key, Duration.ofSeconds(TICKET_TTL)))
          .then();
    } catch (JsonProcessingException e) {
      return Mono.error(new RuntimeException("Failed to serialize ticket data", e));
    }
  }

  public Mono<Void> initSession(String sessionId, Long userId,
                                List<RefreshBeanConfiguration.BingoStepProgressBarBean.RuslottoPrize> levels,
                                List<TicketRedisData> tickets) {
    return initSession(sessionId, userId, levels, tickets, Map.of());
  }

  public Mono<Void> initSession(String sessionId, Long userId,
                                List<RefreshBeanConfiguration.BingoStepProgressBarBean.RuslottoPrize> levels,
                                List<TicketRedisData> tickets,
                                Map<Integer, int[]> initialStateByLevel) {
    Mono<Void> lock = setSessionLock(sessionId, userId);
    Mono<Void> progressBars = initProgressBars(sessionId, levels, initialStateByLevel);
    Mono<Void> ticketsMono = Flux.fromIterable(tickets)
        .flatMap(t -> initTicket(sessionId, userId, t))
        .then();
    return Mono.when(lock, progressBars, ticketsMono);
  }

  public Mono<Void> saveDrawNumbers(String gameType, Long drawId, List<Integer> winNumbers) {
    var key = drawNumbersKey(gameType, drawId);
    return visualisationRedisTemplate.hasKey(key)
        .flatMap(exists -> {
          if (exists) {
            return Mono.empty();
          }
          var values = winNumbers.stream().map(String::valueOf).toArray(String[]::new);
          return visualisationRedisTemplate.opsForList().rightPushAll(key, values)
              .then(visualisationRedisTemplate.expire(key, Duration.ofSeconds(DRAW_WIN_NUMBERS_TTL)))
              .then();
        });
  }

  public Mono<Integer> getDrawPosition(String gameType, Long drawId, Integer number) {
    var key = drawNumbersKey(gameType, drawId);
    return visualisationRedisTemplate.opsForList()
        .indexOf(key, String.valueOf(number))
        .map(pos -> pos != null ? pos.intValue() + 1 : -1)
        .defaultIfEmpty(-1);
  }

  public Mono<Boolean> isNumberInDraw(String gameType, Long drawId, Integer number) {
    return getDrawPosition(gameType, drawId, number)
        .map(pos -> pos > 0);
  }

  public Mono<Boolean> setSelectedNumberBit(String sessionId, Long userId,
                                            String barCode, int bitIndex) {
    var key = ticketKey(sessionId, userId, barCode);
    return visualisationRedisTemplate.opsForHash().get(key, "selected_numbers")
        .flatMap(json -> {
          try {
            int[] selectedNumbers = objectMapper.readValue(json.toString(), int[].class);
            boolean alreadySet = selectedNumbers[bitIndex] == 1;
            selectedNumbers[bitIndex] = 1;
            String updatedJson = objectMapper.writeValueAsString(selectedNumbers);
            return visualisationRedisTemplate.opsForHash()
                .put(key, "selected_numbers", updatedJson)
                .thenReturn(alreadySet);
          } catch (Exception e) {
            return Mono.error(new RuntimeException("Failed to update selected_numbers", e));
          }
        })
        .defaultIfEmpty(true);
  }

  public Mono<Void> setPrizeNumberBit(String sessionId, Long userId,
                                      String barCode, int bitIndex) {
    var key = ticketKey(sessionId, userId, barCode);
    return visualisationRedisTemplate.opsForHash().get(key, "prize_numbers")
        .flatMap(json -> {
          try {
            int[] prizeNumbers = objectMapper.readValue(json.toString(), int[].class);
            prizeNumbers[bitIndex] = 1;
            String updatedJson = objectMapper.writeValueAsString(prizeNumbers);
            return visualisationRedisTemplate.opsForHash()
                .put(key, "prize_numbers", updatedJson)
                .then();
          } catch (Exception e) {
            return Mono.error(new RuntimeException("Failed to update prize_numbers", e));
          }
        });
  }

  public Flux<TicketRedisData> getSessionTickets(String sessionId, Long userId) {
    return visualisationRedisTemplate.keys(ticketPattern(sessionId, userId))
        .flatMap(key -> {
          var barCode = key.substring(key.lastIndexOf(':') + 1);
          return visualisationRedisTemplate.opsForHash().entries(key)
              .collectMap(e -> e.getKey().toString(), e -> e.getValue().toString())
              .map(entries -> parseTicketData(barCode, entries));
        });
  }

  public Mono<Void> initProgressBars(String sessionId, List<RefreshBeanConfiguration.BingoStepProgressBarBean.RuslottoPrize> config) {
    return initProgressBars(sessionId, config, Map.of());
  }

  public Mono<Void> initProgressBars(String sessionId,
                                     List<RefreshBeanConfiguration.BingoStepProgressBarBean.RuslottoPrize> config,
                                     Map<Integer, int[]> initialStateByLevel) {
    return Flux.fromIterable(config)
        .flatMap(prize -> {
          var key = "vg:sess:" + sessionId + ":progress_bar:" + prize.level();
          var initialState = initialStateByLevel.getOrDefault(prize.level(), new int[]{0, 0});
          Map<String, String> progressBarMap = new HashMap<>();
          progressBarMap.put("level", String.valueOf(prize.level()));
          progressBarMap.put("target", String.valueOf(prize.targetCount()));
          progressBarMap.put("closed_total", "0");
          progressBarMap.put("close_count", String.valueOf(initialState[1]));
          progressBarMap.put("filled", String.valueOf(initialState[0]));
          progressBarMap.put("multiplayer", String.valueOf(prize.multiplayer() != null ? prize.multiplayer() : 1));
          progressBarMap.put("reward_rule_id_move",
              prize.rewardRuleIdMove() != null ? String.valueOf(prize.rewardRuleIdMove()) : "");
          progressBarMap.put("reward_rule_id_prize",
              prize.rewardRuleIdPrize() != null ? String.valueOf(prize.rewardRuleIdPrize()) : "");
          return visualisationRedisTemplate.opsForHash().putAll(key, progressBarMap)
              .then(visualisationRedisTemplate.expire(key, Duration.ofSeconds(SESSION_LOCK_TTL)));
        })
        .then();
  }

  public Mono<Void> setClosedTotalAndIncrementCloseCount(String sessionId, int level, int totalMarked) {
    var key = "vg:sess:" + sessionId + ":progress_bar:" + level;
    return visualisationRedisTemplate.opsForHash()
        .put(key, "closed_total", String.valueOf(totalMarked))
        .then(visualisationRedisTemplate.opsForHash().increment(key, "close_count", 1))
        .then();
  }

  public Mono<List<ProgressBarState>> getAllProgressBars(String sessionId) {
    var pattern = "vg:sess:" + sessionId + ":progress_bar:*";
    return visualisationRedisTemplate.keys(pattern)
        .flatMap(key -> visualisationRedisTemplate.opsForHash().entries(key)
            .collectMap(e -> e.getKey().toString(), e -> e.getValue().toString())
            .map(entries -> new ProgressBarState(
                Integer.parseInt(entries.getOrDefault("level", "0")),
                Integer.parseInt(entries.getOrDefault("target", "0")),
                Integer.parseInt(entries.getOrDefault("closed_total", "0")),
                Integer.parseInt(entries.getOrDefault("close_count", "0")),
                Integer.parseInt(entries.getOrDefault("filled", "0")),
                parseNullableInt(entries.get("reward_rule_id_move")),
                parseNullableInt(entries.get("reward_rule_id_prize")),
                Integer.parseInt(entries.getOrDefault("multiplayer", "1"))
            ))
        )
        .collectList()
        .defaultIfEmpty(List.of());
  }

  private Integer parseNullableInt(String value) {
    if (value == null || value.isEmpty()) {
      return null;
    }
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  public Mono<Integer> getDrawNumber(String sessionId, Long drawId) {
    var key = drawStepKey(sessionId, drawId);
    return visualisationRedisTemplate.opsForHash().get(key, "number")
        .map(val -> Integer.parseInt(val.toString()))
        .defaultIfEmpty(0);
  }

  public Mono<Integer> getDrawStep(String sessionId, Long drawId) {
    return visualisationRedisTemplate.opsForHash().get(drawStepKey(sessionId, drawId), "step")
        .map(val -> Integer.parseInt(val.toString()))
        .defaultIfEmpty(0);
  }

  public Mono<Void> setDrawStep(String sessionId, Long drawId, int step, int number) {
    var key = drawStepKey(sessionId, drawId);
    return visualisationRedisTemplate.opsForHash()
        .putAll(key, Map.of(
            "step", String.valueOf(step),
            "number", String.valueOf(number)
        ))
        .then(visualisationRedisTemplate.expire(key, Duration.ofSeconds(SESSION_LOCK_TTL)))
        .then();
  }

  public Mono<List<Integer>> getDrawNumbers(String gameType, Long drawId) {
    var key = drawNumbersKey(gameType, drawId);
    return visualisationRedisTemplate.opsForList().range(key, 0, -1)
        .map(Integer::parseInt)
        .collectList()
        .defaultIfEmpty(List.of());
  }

  private TicketRedisData parseTicketData(String barCode, Map<String, String> entries) {
    try {
      int[] selectedNumbers = objectMapper.readValue(
          entries.getOrDefault("selected_numbers", "[]"), int[].class);
      int[] ticketNumbers = objectMapper.readValue(
          entries.getOrDefault("ticket_numbers", "[]"), int[].class);
      int[] prizeNumbers = objectMapper.readValue(
          entries.getOrDefault("prize_numbers", "[]"), int[].class);
      return new TicketRedisData(barCode, selectedNumbers, ticketNumbers, prizeNumbers);
    } catch (JsonProcessingException e) {
      throw new RuntimeException("Failed to parse ticket data from Redis", e);
    }
  }

  private String sessionLockKey(String sessionId, Long userId) {
    return "vg:lock:" + sessionId + ":" + userId;
  }

  private String launchLockKey(String gameType, Long userId) {
    return "vg:lock:" + gameType + ":" + userId;
  }

  private String progressBarKey(String sessionId, int level) {
    return "vg:sess:" + sessionId + ":progress_bar:" + level;
  }

  private String ticketKey(String sessionId, Long userId, String barCode) {
    return "vg:sess:" + sessionId + ":user:" + userId + ":ticket:" + barCode;
  }

  private String ticketPattern(String sessionId, Long userId) {
    return "vg:sess:" + sessionId + ":user:" + userId + ":ticket:*";
  }

  private String drawNumbersKey(String gameType, Long drawId) {
    return "vg:draw:" + gameType + ":" + drawId + ":numbers";
  }

  private String drawStepKey(String sessionId, Long drawId) {
    return "vg:sess:" + sessionId + ":" + "draw" + drawId + ":step";
  }

  public record TicketRedisData(String barCode, int[] selectedNumbers, int[] ticketNumbers, int[] prizeNumbers) {
  }

  public record ProgressBarState(int level, int targetCount, int closedTotal, int closeCount,
                                 int filled, Integer rewardRuleIdMove, Integer rewardRuleIdPrize,
                                 int multiplayer) {
  }
}
