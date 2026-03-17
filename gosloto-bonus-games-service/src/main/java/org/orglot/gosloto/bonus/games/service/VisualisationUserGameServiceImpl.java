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
  public Mono<Boolean> existsByUserIdAndDrawId(Long userId, Long drawId) {
    return visualisationUserGameRepository.existsByUserIdAndDrawId(userId, drawId);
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
  public Mono<VisualisationUserGameEntity> findBySessionIdAndActiveStatus(String sessionId) {
    return visualisationUserGameRepository.findBySessionIdAndActiveStatus(sessionId);
  }

  @Override
  public Mono<Void> markCellRewardCollected(String sessionId, String barCode, Integer number) {
    return visualisationUserGameRepository.markCellRewardCollected(sessionId, barCode, number);
  }

  @Override
  public Mono<Void> addCellReward(String sessionId, String barCode, Integer number, Long rewardRuleId, String reward) {
    return visualisationUserGameRepository.addCellReward(sessionId, barCode, number, rewardRuleId, reward);
  }
}
