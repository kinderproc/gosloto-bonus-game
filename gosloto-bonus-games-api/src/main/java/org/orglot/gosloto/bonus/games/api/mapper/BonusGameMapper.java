package org.orglot.gosloto.bonus.games.api.mapper;

import org.orglot.bonus.games.model.response.ActiveBonusGames;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.GameTypeResponse;
import org.orglot.gosloto.bonus.games.model.Game;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class BonusGameMapper {

    public AvailableBonusGames toResponse(List<String> availableBonusGames) {
        return AvailableBonusGames.builder().bonusGamesList(availableBonusGames).build();
    }

    public ActiveBonusGames toActiveBonusGamesResponse(List<Game> activeBonusGames) {
       List<GameTypeResponse> games = activeBonusGames.stream()
                .map(game -> GameTypeResponse.builder().gameName(game.name()).code(game.getCode()).build())
                .collect(Collectors.toList());
        return ActiveBonusGames.builder()
                .games(games)
                .build();
    }
}
