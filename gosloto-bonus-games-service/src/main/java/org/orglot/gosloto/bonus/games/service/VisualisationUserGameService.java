package org.orglot.gosloto.bonus.games.service;

import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import reactor.core.publisher.Mono;

public interface VisualisationUserGameService {

  /**
   * Получение актуальной настройки визуализации призов для пользователя для определенной игры
   */
  Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType);

  /**
   * Проверка наличия сессии по идентификатору пользователя и номеру тиража
   */
  Mono<String> findStatusByUserIdAndDrawId(Long userId, Long drawId);

  /**
   * Сохранение сессию
   */
  Mono<Void> save(VisualisationUserGameEntity entity);

  /**
   * Обновление статуса
   */
  Mono<Void> updateStatus(Long id, String status);

  /**
   * Получение активной (незавершенной) сессии юзера
   */
  Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId, Long userId);

  /**
   * Обновление поля с данными о призах
   */
  Mono<Void> updateCellRewards(String sessionId, String cellRewardsJson);

  /**
   * Обновление поля с полученными наградами в резултате игры
   */
  Mono<Void> updateRewards(String sessionId, String rewards);

}
