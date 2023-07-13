package org.orglot.gosloto.bonus.games.client;

import feign.RequestLine;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "bonus-games", url = "${app.services.bonus-games.url}")
public interface BonusGamesClient {
    @RequestLine("GET /api/v1/bonus-games/available")
    AvailableBonusGames getAvailableBonusGames();
}
