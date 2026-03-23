package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Redis операции для визуализации с призами под ячейками
 */
@Service
@Slf4j
public class VisualisationRedisService {

  private static final int SESSION_LOCK_TTL = 600;
  private static final int PROGRESS_BAR_TTL = 5000;
  private static final int TICKET_TTL = 600;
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

  public Mono<Void> refreshSessionTTL(String sessionId, Long userId) {
    var refreshLock = visualisationRedisTemplate.expire(
        sessionLockKey(sessionId, userId), Duration.ofSeconds(SESSION_LOCK_TTL));
    var refreshProgress = visualisationRedisTemplate.expire(
        progressBarKey(sessionId), Duration.ofSeconds(PROGRESS_BAR_TTL));
    var refreshTickets = visualisationRedisTemplate.keys(ticketPattern(sessionId, userId))
        .flatMap(key -> visualisationRedisTemplate.expire(key, Duration.ofSeconds(TICKET_TTL)))
        .then();
    return Mono.when(refreshLock, refreshProgress, refreshTickets);
  }

  public Mono<Void> cleanupSession(String sessionId, Long userId) {
    var delLock = visualisationRedisTemplate.delete(sessionLockKey(sessionId, userId));
    var delProgress = visualisationRedisTemplate.delete(progressBarKey(sessionId));
    var delTickets = visualisationRedisTemplate.keys(ticketPattern(sessionId, userId))
        .collectList()
        .filter(keys -> !keys.isEmpty())
        .flatMap(keys -> visualisationRedisTemplate.delete(Flux.fromIterable(keys)))
        .then();

    return Mono.when(delLock, delProgress, delTickets);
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

  public Mono<Void> setProgressBarTarget(String sessionId, int targetValue) {
    var key = "vg:sess:" + sessionId + ":progress_bar_target";
    return visualisationRedisTemplate.opsForHash()
        .putAll(progressBarKey(sessionId), Map.of(
            "target", String.valueOf(targetValue),
            "closed_total", "0"
        ))
        .then(visualisationRedisTemplate.expire(key, Duration.ofSeconds(PROGRESS_BAR_TTL)))
        .then();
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
                                int progressBarTarget,
                                List<TicketRedisData> tickets) {
    Mono<Void> lock = setSessionLock(sessionId, userId);
    Mono<Void> progress = setProgressBarTarget(sessionId, progressBarTarget);
    Mono<Void> ticketsMono = Flux.fromIterable(tickets)
        .flatMap(t -> initTicket(sessionId, userId, t))
        .then();
    return Mono.when(lock, progress, ticketsMono);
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

  private String sessionLockKey(String sessionId, Long userId) {
    return "vg:lock:" + sessionId + ":" + userId;
  }

  private String launchLockKey(String gameType, Long userId) {
    return "vg:lock:" + gameType + ":" + userId;
  }

  private String progressBarKey(String sessionId) {
    return "vg:sess:" + sessionId + ":progress_bar_target";
  }

  private String drawNumbersKey(String gameType, Long drawId) {
    return "vg:draw:" + gameType + ":" + drawId + ":numbers";
  }

  private String ticketKey(String sessionId, Long userId, String barCode) {
    return "vg:sess:" + sessionId + ":user:" + userId + ":ticket:" + barCode;
  }

  private String ticketPattern(String sessionId, Long userId) {
    return "vg:sess:" + sessionId + ":user:" + userId + ":ticket:*";
  }

  public record TicketRedisData(String barCode, int[] selectedNumbers, int[] ticketNumbers, int[] prizeNumbers) {
  }
}
