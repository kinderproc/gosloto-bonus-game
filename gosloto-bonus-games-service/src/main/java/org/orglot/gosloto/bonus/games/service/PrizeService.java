package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.PrizeType;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.gosloto.bonus.games.model.prize.PrizeCalculationConfig;
import org.orglot.gosloto.bonus.games.model.prize.Range;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeCalculationProperties;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

    public static final int NO_WIN = 0;
    public static final int DEFAULT_INTERVAL_MAX = 10000;
    private static final int RANDOM_MIN = 1;
    private static final List<PrizeCalculationConfig> prizeCalculationConfigList = new ArrayList<>();

    private final GameConfigProperties gameConfigProperties;
    private final PrizeCalculationProperties prizeCalculationProperties;
    private final Random random = new Random();

    @PostConstruct
    private void validatePrizeCalculation() {
        prizeCalculationProperties.getConfigs().forEach(config -> {
            AtomicReference<PrizeType> prizeTypeDefault = new AtomicReference<>();
            if (Objects.isNull(config.getId()) || Objects.isNull(config.getRanges())) {
                throw new RuntimeException("prizeCalculationProperties: config id and range shouldn't be null");
            }
            /*
              Валидация значений в конфиге
             */
            List<Range> ranges = config.getRanges().stream()
                    .peek(range -> {
                        if (Objects.isNull(range.getIntervalEnd()) || Objects.isNull(range.getCount()) ||
                                Objects.isNull(range.getPrizeType())) {
                            throw new RuntimeException("prizeCalculationProperties: interval begin and count " +
                                    "and prize type shouldn't be null");
                        }
                        if (Objects.isNull(prizeTypeDefault.get()) && !PrizeType.EMPTY.equals(range.getPrizeType())) {
                            prizeTypeDefault.set(range.getPrizeType());
                        } else {
                            if (!prizeTypeDefault.get().equals(range.getPrizeType())) {
                                throw new RuntimeException("prizeCalculationProperties: prize type should be EMPTY or any one");
                            }
                        }
                    })
                    .sorted(Comparator.comparing(Range::getIntervalEnd)).toList();
            var newRanges = new ArrayList<>(ranges);
            /*
              Проверяем имеется ли последний диапазон (до 10000) в конфиге, если нет - добавляем
             */
            var maxInterval = Objects.isNull(config.getRangeLimit()) ? DEFAULT_INTERVAL_MAX : config.getRangeLimit();
            var endRange = newRanges.stream().filter(range -> range.getIntervalEnd() == maxInterval).findFirst();
            if (endRange.isEmpty()) {
                newRanges.add(Range.emptyEndRange(maxInterval));
            }
            /*
              Заполняются нижние значения интервалов
             */
            for (int i = 0; i < newRanges.size(); i++) {
                if (i == 0) {
                    newRanges.get(i).setIntervalBegin(RANDOM_MIN);
                    continue;
                }
                newRanges.get(i).setIntervalBegin(newRanges.get(i - 1).getIntervalEnd() + 1);
            }
            var prizeCalculationConfig = new PrizeCalculationConfig();
            prizeCalculationConfig.setId(config.getId());
            prizeCalculationConfig.setRanges(newRanges);
            prizeCalculationConfigList.add(prizeCalculationConfig);
        });
        log.info("Init prize calculation config: {}", prizeCalculationConfigList);
    }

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
            var prizeCalculationConfig = prizeCalculationProperties.getConfigs().stream()
                    .filter(config -> randomId.equals(config.getId()))
                    .findFirst()
                    .orElse(null);
            if (Objects.isNull(prizeCalculationConfig)) {
                log.warn("Null prizeCalculationConfig for get prize");
                return null;
            }
            var maxInterval = Objects.isNull(prizeCalculationConfig.getRangeLimit()) ? DEFAULT_INTERVAL_MAX :
                    prizeCalculationConfig.getRangeLimit();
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
            var prizeCalculationConfig = prizeCalculationProperties.getConfigs().stream()
                    .filter(config -> randomId.equals(config.getId()))
                    .findFirst()
                    .orElse(null);
            if (Objects.isNull(prizeCalculationConfig)) {
                log.warn("Null prizeCalculationConfig for get rewards");
                return null;
            }
            var maxInterval = Objects.isNull(prizeCalculationConfig.getRangeLimit()) ? DEFAULT_INTERVAL_MAX :
                    prizeCalculationConfig.getRangeLimit();
            var range = calculateRange(maxInterval, prizeCalculationConfig.getRanges());

            return Objects.nonNull(range) ? buildReward(range) : null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private Reward buildReward(Range range) {
        return switch (range.getPrizeType()) {
            case RANDOM_PUZZLE_ITEM_NOT_USED -> Reward.builder().type(PrizeType.RANDOM_PUZZLE_ITEM_NOT_USED).build();
            case BONUS -> Reward.builder().value(range.getCount()).type(PrizeType.BONUS).build();
            case EMPTY -> null;
        };
    }

    private List<Integer> getRandomIds(BonusGameType game, Integer modeNumber, Integer price, boolean isPrize) {
        var modeData = gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes().stream()
                .filter(mode -> mode.getId().equals(modeNumber) && mode.getPrice().equals(price))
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
                .map(rule -> checkIfNumberIsWithinInterval(randomNumber, rule.getIntervalBegin(), rule.getIntervalEnd()) ? rule : null)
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
