package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.PrizeSubType;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.config.RefreshBeanConfiguration;
import org.orglot.gosloto.bonus.games.model.prize.Range;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

    public static final int NO_WIN = 0;
    private static final int RANDOM_MIN = 1;

    private final BonusGameSettingsService bonusGameSettingsService;
    private final RefreshBeanConfiguration.RandomConfigsBean prizeCalculationProperties;
    private final Random random = new Random();

    /**
     * Расчет приза (бонусных баллов) по номеру режима, цене и типу игры, используя имеющийся конфиг
     * @param game тип игры
     * @param modeNumber номер режима
     * @param price цена
     * @return количество бонусных баллов
     */
    public List<Integer> getPrize(BonusGameType game, Integer modeNumber, Integer price) {
       var prizeRandomIds = getRandomIds(game, modeNumber, price, true);

        if (Objects.isNull(prizeRandomIds)) {
            log.warn("Null prizeRandomIds for get rewards. Game {}, mode {}, price {}", game.name(), modeNumber, price);
            return null;
        }

        return prizeRandomIds.stream().map(randomId -> {
            var prizeCalculationConfig = prizeCalculationProperties.getRandoms().getRandoms().stream()
                    .filter(config -> randomId.equals(config.getId()))
                    .findFirst()
                    .orElse(null);
            if (Objects.isNull(prizeCalculationConfig)) {
                log.warn("Null prizeCalculationConfig for get prize");
                return null;
            }
            var maxInterval = prizeCalculationConfig.getRangeLimit();
            var range = calculateRange(maxInterval, prizeCalculationConfig.getRanges());
            return Objects.nonNull(range) ? range.getCount() : NO_WIN;
        }).collect(Collectors.toList());
    }

    public List<Reward> getRewards(BonusGameType game, Integer modeNumber, Integer price) {
        var rewardRandomIds = getRandomIds(game, modeNumber, price, false);

        if (Objects.isNull(rewardRandomIds)) {
            log.warn("Null rewardRandomIds for get rewards. Game {}, mode {}, price {}", game.name(), modeNumber, price);
            return null;
        }

        return rewardRandomIds.stream().map(randomId -> {
            var prizeCalculationConfig = prizeCalculationProperties.getRandoms().getRandoms().stream()
                    .filter(config -> randomId.equals(config.getId()))
                    .findFirst()
                    .orElse(null);
            if (Objects.isNull(prizeCalculationConfig)) {
                log.warn("Null prizeCalculationConfig for get rewards");
                return null;
            }
            var maxInterval = prizeCalculationConfig.getRangeLimit();
            var range = calculateRange(maxInterval, prizeCalculationConfig.getRanges());

            return Objects.nonNull(range) ? buildReward(range) : null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private Reward buildReward(Range range) {
        return switch (range.getPrizeType()) {
            case RANDOM_PUZZLE_ITEM_NOT_USED -> Reward.builder().type(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED)
                .value(range.getCount()).build();
            case BONUS -> Reward.builder().value(range.getCount()).type(PrizeType.BONUS).build();
            case ATTEMPT_AT_THE_PRIZE_GAME -> Reward.builder().type(PrizeType.ATTEMPT_AT_THE_PRIZE_GAME).value(range.getCount()).build();
            case CURRENCY, PROFILE_ELEMENTS, TOYS, GARLAND, TOPPER, GIFT, ENVIRONMENT, PHYSICAL -> Reward.builder()
                .prizeSubType(PrizeSubType.valueOf(range.getPrizeSubType()))
                .value(range.getCount())
                .type(range.getPrizeType())
                .id(Objects.nonNull(range.getPrizeId()) ? range.getPrizeId() : null)
                .build();
            case EMPTY -> null;
        };
    }

    private List<Integer> getRandomIds(BonusGameType game, Integer modeNumber, Integer price, boolean isPrize) {
        var modeData = bonusGameSettingsService.getModes(game).stream()
                .filter(mode -> mode.getNumber().equals(modeNumber) && mode.getPrice().equals(price))
                .findFirst()
                .orElse(null);

        if (Objects.isNull(modeData) || Objects.isNull(modeData.getRandomPrizeIds())) {
            log.warn("Null modeData or null randomPrizeId for get prize. Game {}, mode {}, price {}", game.name(), modeNumber, price);
            return null;
        }

        return isPrize ? modeData.getRandomPrizeIds() : modeData.getRandomRewardIds();
    }

    private Range calculateRange(Integer maxInterval, List<Range> rules) {
        var randomNumber = getRandomNumber(maxInterval);
        return rules.stream()
                .map(rule -> checkIfNumberIsWithinInterval(randomNumber, rule.getStart(), rule.getEnd()) ? rule : null)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private int getRandomNumber(Integer maxInterval) {
        return random.nextInt(maxInterval) + RANDOM_MIN;
    }

    private boolean checkIfNumberIsWithinInterval(int randomNumber, int begin, int end) {
        return randomNumber >= begin && randomNumber <= end;
    }
}
