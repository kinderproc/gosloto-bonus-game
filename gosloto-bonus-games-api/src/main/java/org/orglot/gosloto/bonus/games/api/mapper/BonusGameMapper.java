package org.orglot.gosloto.bonus.games.api.mapper;

import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGamesWithCode;
import org.orglot.gosloto.bonus.games.model.Game;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class BonusGameMapper {

    public AvailableBonusGames toResponse(List<String> availableBonusGames) {
        return AvailableBonusGames.builder().bonusGamesList(availableBonusGames).build();
    }

    public BonusGamesWithCode toMapWithCode(List<Game> availableBonusGames) {
        Map<String, Integer> mapGameWithCode = availableBonusGames.stream().collect(Collectors.toMap(Game::name, Game::getCode));
        return BonusGamesWithCode.builder()
                .bonusGamesWithCode(mapGameWithCode)
                .build();
    }
}
