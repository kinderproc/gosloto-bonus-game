package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeRule;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

    public static final int NO_WIN = 0;
    private static final int RANDOM_MIN = 1;
    private static final int RANDOM_LIMIT = 9999;
    private final GameConfigProperties gameConfigProperties;
    private final Random random = new Random();

    public Integer getPrize(Game game, Integer mode, Integer price) {
        if (Objects.isNull(mode) || Objects.isNull(price)) {
            log.error("Null price or mode values for get prize for game {}, mode {}, price {}", game.name(), mode, price);
            return null;
        }

        var prizeRules = gameConfigProperties.getIndividual().get(game.name().toLowerCase()).getPrizeRules();
        List<PrizeRule> rules = prizeRules.values().stream()
                .filter(value -> mode.equals(value.getMode()) && price.equals(value.getPrice()))
                .toList();
        var result = calculatePrize(rules);
        if (Objects.isNull(result)) {
            log.error("Error when calculating for game {}, mode {}, price {}", game.name(), mode, price);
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
        return random.nextInt(RANDOM_LIMIT) + RANDOM_MIN;
    }

    private boolean checkIfNumberIsWithinInterval(int randomNumber, int begin, int end) {
        if (randomNumber >= begin && randomNumber <= end) {
            return true;
        }
        return false;
    }
}
