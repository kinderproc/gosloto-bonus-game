package org.orglot.gosloto.bonus.games.api.mapper;

import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BonusGameMapper {

    public AvailableBonusGames toResponse(List<String> availableBonusGames) {
        return AvailableBonusGames.builder().bonusGamesList(availableBonusGames).build();
    }
}
