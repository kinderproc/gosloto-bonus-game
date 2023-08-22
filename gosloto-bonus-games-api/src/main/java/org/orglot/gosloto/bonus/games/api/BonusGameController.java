package org.orglot.gosloto.bonus.games.api;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.bonus.games.model.response.BonusGame;
import org.orglot.gosloto.bonus.games.api.mapper.BonusGameMapper;
import org.orglot.gosloto.bonus.games.api.util.NotCacheHelper;
import org.orglot.gosloto.bonus.games.service.BonusGameService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bonus-games")
public class BonusGameController {
  private final BonusGameService bonusGameService;
  private final BonusGameMapper bonusGameMapper;

  @GetMapping("/available")
  public AvailableBonusGames getAvailableBonusGames() {
    return bonusGameMapper.toResponse(bonusGameService.getAvailableBonusGames());
  }

  @GetMapping
  public BonusGame getBonusGame(@RequestParam("userId") long userId,
                                @RequestParam("gameType") String gameType) {
    return bonusGameService.getBonusGame(gameType, userId);
  }

  @PostMapping("/buy")
  public Object buy(@RequestBody BonusGameBuy gameBuy, HttpServletResponse resp, @RequestParam("data") String data) {
    NotCacheHelper.setHeadersJson(resp);
    resp.setHeader("Access-Control-Allow-Origin", "*");

    return bonusGameService.buyGame(gameBuy, data);
  }
}
