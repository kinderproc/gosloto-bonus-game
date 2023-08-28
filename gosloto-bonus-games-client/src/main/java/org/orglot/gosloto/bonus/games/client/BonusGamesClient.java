package org.orglot.gosloto.bonus.games.client;

import lombok.NonNull;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGame;
import org.orglot.bonus.games.model.response.BonusGameBuyResponse;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "bonus-games", url = "")
public interface BonusGamesClient {

  @GetMapping("/api/v1/bonus-games/available")
  AvailableBonusGames getAvailableBonusGames();

  @GetMapping("/api/v1/scale-positions/enriched-puzzle-item")
  ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(@RequestParam(value = "gameType") @NonNull String gameType,
                                                                       @RequestParam("userId") long userId);

  @GetMapping("/api/v1/bonus-games")
  BonusGame getBonusGame(@RequestParam("userId") long userId,
                         @RequestParam("gameType") String gameType);

  @GetMapping("/api/v1/bonus-games/buy")
  BonusGameBuyResponse getBonusGame(@RequestBody BonusGameBuy gameBuy);
}
