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
}
