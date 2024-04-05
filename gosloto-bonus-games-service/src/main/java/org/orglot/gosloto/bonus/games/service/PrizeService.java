package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.PrizeRule;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

    public static final int NO_WIN = 0;
    private static final int RANDOM_LIMIT = 9999;
    private final GameConfigProperties gameConfigProperties;

    public Integer getPrize(Game game, Integer mode, Integer price) {
        if (Objects.isNull(mode) || Objects.isNull(price)) {
            log.error("Null price or mode values for get prize for game {}, mode {}, price {}", game.name(), mode, price);
            return null;
        }
        var prizeRules = gameConfigProperties.getIndividual().get(game.name().toLowerCase()).getPrizeRules();
        var result = prizeRules.entrySet().stream()
                .filter(entry -> mode.equals(entry.getValue().getMode()) && price.equals(entry.getValue().getPrice()))
                .findFirst()
                .map(rule -> calculatePrize(rule.getValue()))
                .orElse(null);

        if (Objects.isNull(result)) {
            log.error("Error when calculating for game {}, mode {}, price {}", game.name(), mode, price);
        }
        return result;
    }

    private Integer calculatePrize(PrizeRule rule) {
        var win_prize = rule.getPrize();
        var interval = rule.getInterval();
        var randomResult = (int) (Math.random() * RANDOM_LIMIT);
        if (randomResult < interval) {
            return win_prize;
        }
        return NO_WIN;
    }

}
