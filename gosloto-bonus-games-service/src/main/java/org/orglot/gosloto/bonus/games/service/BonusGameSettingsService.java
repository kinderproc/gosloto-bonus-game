package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameSpecType;
import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.gosloto.bonus.games.config.BonusGameConfigRefreshBean;
import org.orglot.gosloto.bonus.games.model.BonusGameConfig;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.model.ScaleItem;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameSettingsService {

    private final List<BonusGameConfigRefreshBean> gameConfigs;

    public boolean hasScale(String gameType, Integer price) {
        return getByGameType(gameType)
                .getModes().stream()
                .filter(mode -> price.equals(mode.getPrice()))
                .map(Mode::getScale)
                .anyMatch(scale -> !CollectionUtils.isEmpty(scale));
    }

    public Map<Integer, Integer> getScale(String gameType, Integer price) {
        return getByGameType(gameType).getModes().stream()
                .filter(mode -> price.equals(mode.getPrice()))
                .map(Mode::getScale)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow()
                .stream()
                .collect(Collectors.toMap(ScaleItem::getMark, ScaleItem::getPrize));
    }

    public List<Mode> getModes(BonusGameType game) {
        return getByGameType(game.name()).getModes();
    }

    public BonusGameSpecType getSpecType(BonusGameType game) {
        return BonusGameSpecType.valueOf(getByGameType(game.name()).getGameSpec());
    }

    private BonusGameConfig getByGameType(String gameType) {
        return gameConfigs.stream().map(BonusGameConfigRefreshBean::getConfig)
                .filter(Objects::nonNull)
                .filter(bonusGameConfig -> bonusGameConfig.getGameType().equals(gameType))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Config for game type " + gameType + " not found"));
    }

}
