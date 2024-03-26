package org.orglot.gosloto.bonus.games.api;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.request.BonusGameEnd;
import org.orglot.bonus.games.model.request.BonusGamePlay;
import org.orglot.bonus.games.model.response.ActiveBonusGames;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameConfigOrUserSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.gosloto.bonus.games.api.mapper.BonusGameMapper;
import org.orglot.gosloto.bonus.games.service.BonusGameCollectionService;
import org.orglot.gosloto.bonus.games.service.BonusGameService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bonus-games")
public class BonusGameController {
  private final BonusGameService bonusGameService;
  private final BonusGameCollectionService gameCollectionService;
  private final BonusGameMapper bonusGameMapper;

  @GetMapping("/available")
  @Deprecated
  public AvailableBonusGames getAvailableBonusGames() {
    return bonusGameMapper.toResponse(bonusGameService.getAvailableBonusGames());
  }

  @GetMapping("/all")
  public ActiveBonusGames getActiveBonusGames() {
    return bonusGameMapper.toActiveBonusGamesResponse(bonusGameService.getActiveBonusGames());
  }

  @GetMapping
  public BonusGameConfigOrUserSession getBonusGameConfig(@RequestParam("userId") long userId, @RequestParam("gameType") String gameType) {
    return bonusGameService.getBonusGameConfigOrSessionUUID(gameType, userId);
  }

  @PostMapping("/buy")
  public BonusGameBuyStatus buy(@RequestBody BonusGameBuy gameBuy) {
    return bonusGameService.buyGame(gameBuy);
  }

  @GetMapping("/buy/status")
  @Deprecated
  public BonusGameBuyStatus buyStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId) {
    return bonusGameService.buyStatus(sessionUUID, userId);
  }

  @PostMapping("/play")
  public BonusGamePlayStatus play(@RequestBody BonusGamePlay gamePlay) {
    return bonusGameService.play(gamePlay);
  }

  @GetMapping("/play/status")
  public BonusGamePlayStatus playStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId) {
    return bonusGameService.playStatus(sessionUUID, userId);
  }

  @GetMapping("/collection")
  public List<BonusGameCollection> getUserCollection(@RequestParam("userId") Long userId) {
    return gameCollectionService.getUserCollection(userId);
  }

  @PostMapping("/end")
  boolean bonusGameEnd(@RequestBody BonusGameEnd bonusGameEnd) {
    return bonusGameService.endBonusGame(bonusGameEnd);
  }

  @GetMapping("/transfer/status")
  BonusGameTransferStatus transferStatus(@RequestParam("sessionUUID") UUID sessionUUID, @RequestParam("userId") Long userId) {
    return bonusGameService.transferStatus(sessionUUID, userId);
  }
}
