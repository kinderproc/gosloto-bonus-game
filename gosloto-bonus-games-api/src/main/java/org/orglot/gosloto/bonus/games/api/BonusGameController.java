package org.orglot.gosloto.bonus.games.api;

import lombok.RequiredArgsConstructor;
import org.orglot.bonus.games.model.response.AvailableBonusGames;
import org.orglot.gosloto.bonus.games.api.mapper.BonusGameMapper;
import org.orglot.gosloto.bonus.games.service.BonusGameService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
