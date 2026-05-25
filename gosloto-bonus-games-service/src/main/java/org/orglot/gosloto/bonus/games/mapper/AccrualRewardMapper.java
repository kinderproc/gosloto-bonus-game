package org.orglot.gosloto.bonus.games.mapper;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.gosloto.bonus.accrual.model.dto.RewardDto;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.model.PaymentKind;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@UtilityClass
@Slf4j
public final class AccrualRewardMapper {

  public static List<Reward> toRewards(UserSession session, int prizeSum, List<RewardDto> rewards) {
    if (CollectionUtils.isEmpty(rewards)) {
      return List.of();
    }

    var source = new ArrayList<>(rewards);
    if (prizeSum > 0) {
      for (int i = 0; i < source.size(); i++) {
        if (isMainReward(session, prizeSum, source.get(i))) {
          source.remove(i);
          break;
        }
      }
    }

    List<Reward> result = new ArrayList<>();
    for (RewardDto reward : source) {
      Reward mappedReward = toReward(reward);
      if (mappedReward.getType() != PrizeType.EMPTY) {
        result.add(mappedReward);
      }
    }

    return result;
  }

  private static boolean isMainReward(UserSession session, int prizeSum, RewardDto reward) {
    if (PaymentKind.CURRENCY.name().equalsIgnoreCase(session.getPaymentKind())) {
      return PrizeType.CURRENCY.name().equals(reward.getType()) &&
          reward.getCount() == prizeSum &&
          Objects.equals(session.getPaymentId(), reward.getSubType());
    }

    return PrizeType.BONUS.name().equals(reward.getType()) && reward.getCount() == prizeSum;
  }

  private static Reward toReward(RewardDto source) {
    PrizeSubType prizeSubType = parsePrizeSubTypeOrNull(source.getSubType(), source.getType());

    return Reward.builder()
        .type(getPrizeType(source, prizeSubType))
        .prizeSubType(source.getSubType())
        .value((long) Math.toIntExact(source.getCount()))
        .id(source.getObjectId() == null ? null : Long.valueOf(source.getObjectId()))
        .url(source.getImageBasic())
        .description(source.getDescription())
        .name(source.getName())
        .build();
  }

  private static PrizeSubType parsePrizeSubTypeOrNull(String subType, String accrualRewardType) {
    if (subType == null || subType.isBlank()) {
      return null;
    }
    try {
      return PrizeSubType.valueOf(subType);
    } catch (IllegalArgumentException e) {
      if (log.isDebugEnabled()) {
        log.debug("Unknown accrual reward prizeSubType '{}' (accrual type={}), using null: {}",
            subType, accrualRewardType, e.getMessage());
      }
      return null;
    }
  }

  private static PrizeType getPrizeType(RewardDto source, PrizeSubType prizeSubType) {
    if ("STUFF".equals(source.getType())) {
      return prizeSubType == null ? PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED : prizeSubType.getType();
    }
    return PrizeType.valueOf(source.getType());
  }
}
