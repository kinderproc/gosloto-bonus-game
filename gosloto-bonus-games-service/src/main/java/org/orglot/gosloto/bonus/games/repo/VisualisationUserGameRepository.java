package org.orglot.gosloto.bonus.games.repo;

import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import reactor.core.publisher.Mono;

/**
 * Репозиторий с обработкой сессии визуализации призов под ячейками
 */
public interface VisualisationUserGameRepository {

  /**
   * Получение незавершенную сессии по визуализации призов под ячейками для пользователя
   *
   * @param userId идентификатор пользователя
   * @param gameType тип игры
   * @return Сессия визуализации
   */
  Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType);

  /**
   * Проверка существования сессии по номеру тиража
   *
   * @param userId идентификатор пользователя
   * @param drawId идентификатор сессии
   * @return Признак наличия сессии
   */
  Mono<String> findStatusByUserIdAndDrawId(Long userId, Long drawId);

  /**
   * Сохранение сессии визуализации
   *
   * @param entity Модель сессии
   * @return пустой результат при успешном выполнении
   */
  Mono<Void> save(VisualisationUserGameEntity entity);

  /**
   * Обновление статуса сесии
   *
   * @param id Идентификатор сессии
   * @param status Статус
   * @return пустой результат при успешном выполнении
   */
  Mono<Void> updateStatus(Long id, String status);

  /**
   * Получение активной (незавершенной) сессии юзера
   *
   * @param sessionId Номер сессии
   * @param userId идентификатор пользователя
   * @return Данные о сессии
   */
  Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId, Long userId);

  /**
   * Обновление поля с данными о призах
   *
   * @param sessionId Номер сессии
   * @param cellRewards Обновленный JSON с с данными о призах
   * @return пустой результат при успешном выполнении
   */
  Mono<Void> updateCellRewards(String sessionId, String cellRewards);

  /**
   * Обновление поля с полученными наградами в резултате игры
   *
   * @param sessionId Номер сессии
   * @param rewards Награда
   * @return пустой результат при успешном выполнении
   */
  Mono<Void> updateRewards(String sessionId, String rewards);
}
