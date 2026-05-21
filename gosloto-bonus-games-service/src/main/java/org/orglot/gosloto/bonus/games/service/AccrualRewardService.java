package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import org.gosloto.bonus.accrual.model.dto.RewardDto;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.puzzle.PuzzleItem;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.mapper.AccrualRewardMapper;
import org.orglot.gosloto.bonus.games.model.PuzzleItemWithSessionCreateDate;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.UserPuzzleItemService;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccrualRewardService {

  private final RewardService rewardService;
  private final UserPuzzleItemService userPuzzleItemService;
  private final UserProfileService userProfileService;
  private final DecorationNameResolver decorationNameResolver;

  /**
   * Возвращает идентификаторы собранных кусочков пазла до списания, но только если среди правил доп. наград
   * встречается рандомный, чтобы после начисления сопоставить новые пазлы с наградами
   */
  public Mono<Set<Long>> getCollectedPuzzleItemIds(long userId, List<Integer> rewardRuleIds) {
    if (CollectionUtils.isEmpty(rewardRuleIds)) {
      return Mono.just(Set.of());
    }

    return rewardService.getPossibleRewardsByRandomIds(rewardRuleIds.stream()
            .map(Long::valueOf)
            .toList())
        .map(Reward::getType)
        .filter(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED::equals)
        .hasElements()
        .flatMap(hasPuzzleRewards -> hasPuzzleRewards ? getCollectedPuzzleItemIds(userId) : Mono.just(Set.of()));
  }

  private Mono<Set<Long>> getCollectedPuzzleItemIds(long userId) {
    return getCollectedPuzzleItems(userId)
        .map(items -> items.stream()
            .map(PuzzleItemWithSessionCreateDate::getId)
            .collect(Collectors.toSet()));
  }

  /**
   * Маппинг и обработка списка наград из начисления: выкидывается дублирующая основная выплата,
   * пазлы с плейсхолдерами обогащаются, имена/URL подтягиваются по типам
   */
  public Mono<List<Reward>> toRewards(UserSession session,
                                      int prizeSum,
                                      List<RewardDto> sourceRewards,
                                      Set<Long> collectedPuzzleItemIdsBefore) {
    List<Reward> rewards = AccrualRewardMapper.toRewards(session, prizeSum, sourceRewards);
    if (CollectionUtils.isEmpty(rewards)) {
      return Mono.just(rewards);
    }

    boolean hasPuzzleRewardsToEnrich = rewards.stream().anyMatch(this::isPuzzleRewardWithoutDetails);
    if (!hasPuzzleRewardsToEnrich) {
      return normalizeRewards(rewards);
    }

    return getCollectedPuzzleItems(session.getUserId())
        .map(collectedPuzzleItems -> enrichPuzzleRewards(rewards, collectedPuzzleItems, collectedPuzzleItemIdsBefore))
        .flatMap(this::normalizeRewards);
  }

  private Mono<List<PuzzleItemWithSessionCreateDate>> getCollectedPuzzleItems(long userId) {
    return userPuzzleItemService.findAllEnrichUser(userId, null)
        .map(items -> items.stream()
            .filter(item -> item.getCreateDate() != null)
            .sorted(Comparator.comparing(PuzzleItemWithSessionCreateDate::getId))
            .toList());
  }

  private List<Reward> enrichPuzzleRewards(List<Reward> rewards,
                                           List<PuzzleItemWithSessionCreateDate> collectedPuzzleItems,
                                           Set<Long> collectedPuzzleItemIdsBefore) {
    List<PuzzleItemWithSessionCreateDate> newPuzzleItems = collectedPuzzleItems.stream()
        .filter(item -> !collectedPuzzleItemIdsBefore.contains(item.getId()))
        .toList();

    if (CollectionUtils.isEmpty(newPuzzleItems)) {
      return rewards;
    }

    List<Reward> result = new ArrayList<>();
    int newPuzzleItemIndex = 0;

    for (Reward reward : rewards) {
      if (!isPuzzleRewardWithoutDetails(reward)) {
        result.add(reward);
        continue;
      }

      int puzzleItemsCount = reward.getValue() == null || reward.getValue().intValue() <= 0 ? 1 : reward.getValue().intValue();
      int enrichedRewardsCount = 0;

      while (enrichedRewardsCount < puzzleItemsCount && newPuzzleItemIndex < newPuzzleItems.size()) {
        result.add(toPuzzleReward(newPuzzleItems.get(newPuzzleItemIndex)));
        newPuzzleItemIndex++;
        enrichedRewardsCount++;
      }

      if (enrichedRewardsCount == 0) {
        result.add(reward);
        continue;
      }

      if (enrichedRewardsCount < puzzleItemsCount) {
        Reward remainingReward = Reward.builder()
            .type(reward.getType())
            .id(reward.getId())
            .url(reward.getUrl())
            .value((long) puzzleItemsCount - enrichedRewardsCount)
            .prizeSubType(reward.getPrizeSubType())
            .description(reward.getDescription())
            .name(reward.getName())
            .build();
        result.add(remainingReward);
      }
    }

    return result;
  }

  private Reward toPuzzleReward(PuzzleItemWithSessionCreateDate puzzleItem) {
    Reward reward = Reward.builder()
        .type(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED)
        .value(1L)
        .build();

    return rewardService.fillRewardByPuzzleItemInfo(reward, PuzzleItem.builder()
        .id(puzzleItem.getId())
        .url(puzzleItem.getUrl())
        .position(puzzleItem.getPosition())
        .puzzleId(puzzleItem.getPuzzleId())
        .puzzleName(puzzleItem.getPuzzleName())
        .build());
  }

  private boolean isPuzzleRewardWithoutDetails(Reward reward) {
    return reward.getType() == PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED &&
        (reward.getUrl() == null || reward.getDescription() == null);
  }

  private Mono<List<Reward>> normalizeRewards(List<Reward> rewards) {
    if (CollectionUtils.isEmpty(rewards)) {
      return Mono.just(rewards);
    }

    return Flux.fromIterable(rewards)
        .flatMap(this::normalizeReward)
        .collectList();
  }

  private Mono<Reward> normalizeReward(Reward reward) {
    if (reward == null || reward.getType() == PrizeType.EMPTY) {
      return Mono.just(reward);
    }

    return switch (reward.getType()) {
      case RANDOM_PUZZLE_ITEM_NOT_USED -> Mono.just(Reward.builder()
          .type(reward.getType())
          .id(reward.getId())
          .url(reward.getUrl())
          .value(reward.getValue())
          .description(reward.getDescription())
          .build());
      case BONUS, ATTEMPT_AT_THE_PRIZE_GAME -> Mono.just(Reward.builder()
          .type(reward.getType())
          .value(reward.getValue())
          .build());
      case PROFILE_ELEMENTS -> normalizeProfileElementReward(reward);
      default -> Mono.just(fillRewardName(Reward.builder()
          .type(reward.getType())
          .id(reward.getId())
          .value(reward.getValue())
          .prizeSubType(reward.getPrizeSubType())
          .build()));
    };
  }

  private Mono<Reward> normalizeProfileElementReward(Reward reward) {
    Reward normalizedReward = fillRewardName(Reward.builder()
        .type(reward.getType())
        .id(reward.getId())
        .value(reward.getValue())
        .prizeSubType(reward.getPrizeSubType())
        .url(reward.getUrl())
        .build());

    if (normalizedReward.getId() == null || normalizedReward.getUrl() != null) {
      return Mono.just(normalizedReward);
    }

    return userProfileService.getElementUrl(normalizedReward.getId().intValue())
        .map(url -> {
          normalizedReward.setUrl(url);
          return normalizedReward;
        })
        .defaultIfEmpty(normalizedReward);
  }

  private Reward fillRewardName(Reward reward) {
    PrizeSubType prizeSubType = reward.getPrizeSubType();
    if (prizeSubType == null) {
      return reward;
    }

    String name = decorationNameResolver.resolve(prizeSubType.name());
    if (name != null && !name.isEmpty()) {
      reward.setName(name);
    }

    return reward;
  }
}
