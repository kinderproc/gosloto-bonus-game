package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.prize.PrizeCalculationConfig;
import org.orglot.gosloto.bonus.games.model.prize.PrizeType;
import org.orglot.gosloto.bonus.games.model.prize.Range;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeCalculationProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeRule;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import javax.annotation.PostConstruct;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

    public static final int NO_WIN = 0;
    public static final int INTERVAL_MAX = 10000;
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
            var endRange = newRanges.stream().filter(range -> range.getIntervalEnd() == INTERVAL_MAX).findFirst();
            if (endRange.isEmpty()) {
                newRanges.add(Range.emptyEndRange());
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
        log.info(prizeCalculationConfigList.toString());
    }

    public Integer getPrize(Game game, Integer mode, Integer price) {
        if (Objects.isNull(mode) || Objects.isNull(price)) {
            log.warn("Null price or mode values for get prize for game {}, mode {}, price {}", game.name(), mode, price);
            return null;
        }

        var prizeRules = gameConfigProperties.getIndividual().get(game.name().toLowerCase()).getPrizeRules();
        List<PrizeRule> rules = prizeRules.values().stream()
                .filter(value -> mode.equals(value.getMode()) && price.equals(value.getPrice()))
                .toList();
        var result = calculatePrize(rules);
        if (Objects.isNull(result)) {
            log.warn("Error when calculating for game {}, mode {}, price {}", game.name(), mode, price);
        }
        return result;
    }

    private Integer calculatePrize(List<PrizeRule> rules) {
        var randomNumber = getRandomNumber();
        return rules.stream()
                .map(rule -> checkIfNumberIsWithinInterval(randomNumber, rule.getIntervalBegin(), rule.getIntervalEnd()) ? rule : null)
                .filter(Objects::nonNull)
                .findFirst()
                .map(PrizeRule::getPrize)
                .orElse(NO_WIN);
    }

    private int getRandomNumber() {
        return random.nextInt(INTERVAL_MAX) + RANDOM_MIN;
    }

    private boolean checkIfNumberIsWithinInterval(int randomNumber, int begin, int end) {
        if (randomNumber >= begin && randomNumber <= end) {
            return true;
        }
        return false;
    }
}
