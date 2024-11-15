package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.user.service.client.grpc.UserServiceGrpcClient;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Сервис для работы с профилем пользователя
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class UserProfileService {

  private final UserServiceGrpcClient userServiceGrpcClient;

  /**
   * Добавление элемента в профиль пользователю, если этого элемента еще нет
   *
   * @param userId      ID пользователя
   * @param elementType Тип элемента
   * @param elementId   ID элемента
   */
  public Mono<Void> addUserElement(long userId, @NonNull String elementType, int elementId) {
    return userServiceGrpcClient.profileElementOperation().getAllByUser(userId, elementType)
        .flatMap(elements -> {
          boolean elementExists = elements.stream()
              .anyMatch(el -> el.getType().equals(elementType) && el.getId() == elementId);
          if (elementExists) {
            log.debug("User already have {} with id {}", elementType, elementId);
            return Mono.empty();
          }
          return userServiceGrpcClient.profileElementOperation().addUserElement(userId, elementType, elementId)
              .doOnSuccess(res -> log.debug("Element {} with id {} was added to profile of user {}", elementType, elementId, userId));
        });
  }

}
