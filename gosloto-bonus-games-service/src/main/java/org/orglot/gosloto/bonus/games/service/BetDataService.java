package org.orglot.gosloto.bonus.games.service;

import org.orglot.bonus.games.model.GameMode;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.game.GameType;
import org.orglot.gosloto.game.betdata.BetData;
import org.orglot.gosloto.game.betdata.BetType;
import org.orglot.gosloto.game.games.instant.SimpleInstantBetData;
import org.orglot.gosloto.game.games.instant.extra.TochnoExtra;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class BetDataService {
    private static final List<TochnoExtra.SerialType> SWEETS_CARNIVAL_EXTRA = List.of(TochnoExtra.SerialType.L, TochnoExtra.SerialType.M,
            TochnoExtra.SerialType.N, TochnoExtra.SerialType.O);
    private static final List<TochnoExtra.SerialType> LUCKY_CHARGE_EXTRA = List.of(TochnoExtra.SerialType.P, TochnoExtra.SerialType.Q,
            TochnoExtra.SerialType.R, TochnoExtra.SerialType.S);
    
    public BetData getBetData(BonusGameBuy gameBuy, Integer mode, Integer price) {
        Game game = Game.valueOf(gameBuy.getGameType());
        BetData betData = null;
        if (Game.SWEETS_CARNIVAL.equals(game)) {
            // Карнавал сладостей — TOCHNO_BONUS / tochno_bonus
            betData = new SimpleInstantBetData(GameType.TOCHNO_BONUS, BetType.AUTO, getExtra(game, price));
        } else if (Game.LUCKY_CHARGE.equals(game)) {
            // Заряд удачи — TOCHNO_BONUS / tochno_bonus
            betData = new SimpleInstantBetData(GameType.TOCHNO_BONUS, BetType.AUTO, getExtra(game, price));
        } else if (Game.SAPPER.equals(game)) {
            betData = new SimpleInstantBetData(GameType.MINESWEEPER_BONUS, BetType.AUTO,
                    GameMode.builder().mode(mode).price(price).build());
        }
        // else if (Game.TREASURE_ISLAND.equals(game)) {
        //     // Остров сокровищ — MINESWEEPER_BONUS / sapper_bonus
        //     MinesweeperExtra.SerialType st = MinesweeperExtra.SerialType.S1;
        //     betData = new SimpleInstantBetData(GameType.MINESWEEPER_BONUS, BetType.AUTO, new MinesweeperExtra(st));
        // }

        return betData;
    }

    private TochnoExtra getExtra(Game game, Integer price) {
        return switch (game) {
            case SWEETS_CARNIVAL -> SWEETS_CARNIVAL_EXTRA.stream()
                    .filter(s -> Objects.equals(price, s.getBonusPrice()))
                    .findFirst().map(TochnoExtra::new).orElse(null);
            case LUCKY_CHARGE -> LUCKY_CHARGE_EXTRA.stream()
                    .filter(s -> Objects.equals(price, s.getBonusPrice()))
                    .findFirst().map(TochnoExtra::new).orElse(null);
            default -> throw new IllegalStateException("Unexpected value: " + game);
        };
    }
}
