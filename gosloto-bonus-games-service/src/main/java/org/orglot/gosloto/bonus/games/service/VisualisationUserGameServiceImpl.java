package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.orglot.gosloto.bonus.games.model.VisualisationUserGameEntity;
import org.orglot.gosloto.bonus.games.repo.VisualisationUserGameRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class VisualisationUserGameServiceImpl implements VisualisationUserGameService {

  private final VisualisationUserGameRepository visualisationUserGameRepository;

  @Override
  public Mono<VisualisationUserGameEntity> getVisualisationUserGameSession(Long userId, String gameType) {
    return visualisationUserGameRepository.getVisualisationUserGameSession(userId, gameType);
  }

  @Override
  public Mono<String> findStatusByUserIdAndDrawId(Long userId, Long drawId) {
    return visualisationUserGameRepository.findStatusByUserIdAndDrawId(userId, drawId);
  }

  @Override
  public Mono<Void> save(VisualisationUserGameEntity entity) {
    return visualisationUserGameRepository.save(entity);
  }

  @Override
  public Mono<Void> updateStatus(Long id, String status) {
    return visualisationUserGameRepository.updateStatus(id, status);
  }

  @Override
  public Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId, Long userId) {
    return visualisationUserGameRepository.findBySessionIdAndActiveStatus(sessionId, userId);
  }

  @Override
  public Mono<Void> updateCellRewards(String sessionId, String cellRewards) {
    return visualisationUserGameRepository.updateCellRewards(sessionId, cellRewards);
  }

  @Override
  public Mono<Void> updateRewards(String sessionId, String rewards) {
    return visualisationUserGameRepository.updateRewards(sessionId, rewards);
  }
}
