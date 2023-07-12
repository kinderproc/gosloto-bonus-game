package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.app.model.game.config.GameSettings;
import org.orglot.gosloto.app.model.game.model.GameSiteModel;
import org.orglot.gosloto.commons.legacy.json.Dynamic;
import org.orglot.gosloto.game.GameType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {

    @Autowired
    private GameSiteModel gameSiteModel;

    public List<String> getAvailableBonusGames() {
        List<String> availableBonusGames = new ArrayList<>();
        GameSettings settings = gameSiteModel.get(GameType.TOCHNO_BONUS).getSettings();
        if (settings.isActive()) {
            Dynamic extra = settings.getExtra();
            if (extra != null && extra.get("enabledDesigns") != null) {
                for (Dynamic d : extra.get("enabledDesigns")) {
                    availableBonusGames.add("tochno_bonus" + d.toString());
                }
            } else {
                availableBonusGames.add("tochno_bonusd");
            }
        }
        settings = gameSiteModel.get(GameType.NAPERSTKI_BONUS).getSettings();
        if (settings.isActive()) {
            Dynamic extra = settings.getExtra();
            if (extra != null && extra.get("enabledDesigns") != null) {
                for (Dynamic d : extra.get("enabledDesigns")) {
                    availableBonusGames.add("naperstki_bonus" + d.toString());
                }
            } else {
                availableBonusGames.add("naperstki_bonusk");
                availableBonusGames.add("naperstki_bonusl");
                availableBonusGames.add("naperstki_bonusm");
                availableBonusGames.add("naperstki_bonusn");
            }
        }
        if (gameSiteModel.get(GameType.MINESWEEPER_BONUS).getSettings().isActive()) {
            availableBonusGames.add("sapper_bonus_s2");
        }
        if (gameSiteModel.get(GameType.POBELOCHKA_BONUS).getSettings().isActive()) {
            availableBonusGames.add("pobelochka_bonus_samovolochka_s2");
        }
        if (gameSiteModel.get(GameType.FIFTY_FIFTY_BONUS).getSettings().isActive()) {
            availableBonusGames.add("game50x50_bonus");
        }
        return availableBonusGames;
    }
}
