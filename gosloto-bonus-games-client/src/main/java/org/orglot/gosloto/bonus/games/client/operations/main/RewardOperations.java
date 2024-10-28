package org.orglot.gosloto.bonus.games.client.operations.main;

import org.orglot.bonus.games.model.request.ApplyRewardUserData;
import org.orglot.bonus.games.model.response.Reward;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface RewardOperations {
  Flux<Reward> getRandomRewardsByRandomIds(List<Integer> randomIds);

  Mono<Reward> applyReward(Reward reward, ApplyRewardUserData userData);

  Flux<Reward> getAndApplyRewards(List<Integer> randomIds, ApplyRewardUserData userData);
}
