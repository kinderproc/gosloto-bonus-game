package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.properties.GameConfigProperties;
import org.orglot.gosloto.bonus.games.properties.Mode;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.StringTokenizer;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {

    private final GameConfigProperties gameConfigProperties;

    public boolean hasScale(String gameType, Integer price) {
        return gameConfigProperties.getIndividual().get(gameType.toLowerCase(Locale.ROOT)).getModes().stream()
                .filter(mode -> price.equals(mode.getPrice()))
                .map(Mode::getScale)
                .anyMatch(Objects::nonNull);
    }

    public Map<Integer, Integer> getScale(String gameType, Integer price) {
        return gameConfigProperties.getIndividual().get(gameType.toLowerCase(Locale.ROOT)).getModes().stream()
                .filter(mode -> price.equals(mode.getPrice()))
                .map(Mode::getScale)
                .filter(Objects::nonNull)
                .findFirst()
                .map(this::convertStringToMap)
                .orElse(Map.of());
    }

    public List<Mode> getModes(BonusGameType game) {
        return gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes();
    }

    private Map<Integer, Integer> convertStringToMap(String data) {
        Map<Integer, Integer> map = new HashMap<>();
        StringTokenizer tokenizer = new StringTokenizer(data, " ");

        while (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();
            String[] keyValue = token.split("=");
            map.put(Integer.valueOf(keyValue[0]), Integer.valueOf(keyValue[1]));
        }
        return map;
    }

    /**
     * Рассчитывается порядковый номер стоимости из списка всех стоимостей игры
     *
     * @param game тип игры
     * @param price стоимость сессии
     * @return порядковый номер стоимости из списка всех стоимостей игры
     */
    public Integer getPriceIndex(BonusGameType game, int price) {
        var prices = gameConfigProperties.getIndividual().get(game.name().toLowerCase(Locale.ROOT)).getModes()
                .stream()
                .sorted((o1, o2) -> {
                    Integer modeAndPrice1 = Integer.parseInt(String.valueOf(o1.getId() + o1.getPrice()));
                    Integer modeAndPrice2 = Integer.parseInt(String.valueOf(o2.getId() + o2.getPrice()));
                    return modeAndPrice1.compareTo(modeAndPrice2);
                })
                .map(Mode::getPrice).toList();
        return IntStream.range(0, prices.size())
                .filter(i -> price == prices.get(i))
                .findFirst()
                .orElse(0);
    }
}
