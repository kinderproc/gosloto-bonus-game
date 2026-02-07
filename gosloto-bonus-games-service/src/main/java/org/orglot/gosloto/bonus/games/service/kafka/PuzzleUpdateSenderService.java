package org.orglot.gosloto.bonus.games.service.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.orglot.gosloto.bonus.games.model.kafka.PuzzleUpdateMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

import java.util.List;

@Slf4j
@Service
public class PuzzleUpdateSenderService {

  private final ObjectMapper objectMapper;
  private final KafkaSender<String, String> sender;
  private final String updateTopic;

  public PuzzleUpdateSenderService(ObjectMapper objectMapper,
                                   KafkaSender<String, String> sender,
                                   @Value("${messaging.kafka.bonus-game.topic.puzzle-items:bonus.games.puzzles.update}")
                                   String updateTopic) {
    this.objectMapper = objectMapper;
    this.sender = sender;
    this.updateTopic = updateTopic;
  }

  /**
   * Отправка события об изменении пазлов
   *
   * @param userId ID пользователя
   * @param items Список ID элементов пазлов
   * @param action Действие (ADDED/REMOVED)
   */
  public Mono<Void> sendUpdate(Long userId, List<Long> items, String action) {
    if (items == null || items.isEmpty()) {
      return Mono.empty();
    }

    PuzzleUpdateMessage message = PuzzleUpdateMessage.builder()
        .userId(userId)
        .items(items)
        .action(action)
        .build();

    return sendInternal(message);
  }

  private Mono<Void> sendInternal(PuzzleUpdateMessage message) {
    try {
      String json = objectMapper.writeValueAsString(message);
      String key = String.valueOf(message.getUserId());

      SenderRecord<String, String, Void> outboundRecord = SenderRecord.create(new ProducerRecord<>(updateTopic, key, json), null);
      return sender.send(Mono.just(outboundRecord))
          .then()
          .doOnError(e -> log.error("Sending failed for topic: {} with error: {}", updateTopic, e.getMessage()));
    } catch (JsonProcessingException e) {
      log.error("Serialization failed for message: {} with error: {}", message, e.getMessage());
      return Mono.error(new RuntimeException(e.getMessage()));
    }
  }
}
