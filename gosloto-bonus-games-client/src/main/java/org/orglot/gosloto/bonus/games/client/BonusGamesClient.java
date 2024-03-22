package org.orglot.gosloto.bonus.games.client;

import lombok.NonNull;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameStateOrUserSession;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.BonusGamesWithCode;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "bonus-games", url = "${app.services.bonus-game.url}")
public interface BonusGamesClient {

  @Deprecated
  @GetMapping("/api/v1/bonus-games/available")
  AvailableBonusGames getAvailableBonusGames();

  @GetMapping("/all")
  BonusGamesWithCode getActiveBonusGames();

  @GetMapping("/api/v1/scale-positions/enriched-puzzle-item")
  ScalePositionsEnrichedPuzzleItem getScalePositionsEnrichedPuzzleItem(@RequestParam(value = "gameType") @NonNull String gameType,
                                                                       @RequestParam("userId") long userId);

  @GetMapping("/api/v1/scale-positions/all-enriched-puzzle-item")
  AllScalePositionsEnrichedPuzzleItem getAllScalePositionsEnrichedPuzzleItem(@RequestParam("userId") long userId);

  @GetMapping("/api/v1/bonus-games")
  BonusGameStateOrUserSession getBonusGame(@RequestParam("userId") long userId,
                                           @RequestParam("gameType") String gameType);

  @GetMapping("/api/v1/bonus-games/state")
  BonusGameStateOrUserSession getBonusGameStatesOrSessionUUID(@RequestParam("userId") long userId,
                                           @RequestParam("gameType") String gameType);

  @PostMapping(value = "/api/v1/bonus-games/buy", consumes = "application/json")
  BonusGameBuyStatus bonusGameBuy(@RequestBody BonusGameBuy gameBuy);

  @GetMapping("/api/v1/bonus-games/buy/status")
  BonusGameBuyStatus getBonusGameBuyStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId);

  @PostMapping(value = "/api/v1/bonus-games/play", consumes = "application/json")
  BonusGamePlayStatus bonusGamePlay(@RequestBody BonusGamePlay gamePlay);

  @GetMapping("/api/v1/bonus-games/play/status")
  BonusGamePlayStatus getBonusGamePlayStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId);

  @PostMapping(value = "/api/v1/bonus-games/end", consumes = "application/json")
  boolean bonusGameEnd(@RequestBody BonusGameEnd bonusGameEnd);

  @GetMapping("/api/v1/bonus-games/collection")
  List<BonusGameCollection> getUserCollection(@RequestParam("userId") Long userId);

  @GetMapping("/transfer/status")
  BonusGameTransferStatus transferStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId);

}
