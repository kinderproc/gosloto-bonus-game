package org.orglot.gosloto.bonus.games.service;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.response.BonusGame;
import org.orglot.gosloto.app.model.game.config.GameSettings;
import org.orglot.gosloto.app.model.game.model.GameSiteModel;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.commons.legacy.json.Dynamic;
import org.orglot.gosloto.game.GameType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {

  @Autowired
  private GameSiteModel gameSiteModel;
  private final ScalePositionService scalePositionService;
  private final UsersSessionsRepository usersSessionsRepository;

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

  /**
   * Метод для получения информации о бонусной игре для указанного типа игры и идентификатора пользователя.
   * Если существует активная сессия пользователя для указанного типа игры и идентификатора пользователя,
   * и сессия была создана до текущей даты и времени, возвращает объект BonusGame с идентификатором сессии.
   * Если не найдена активная сессия пользователя или сессия была создана после текущей даты и времени,
   * получает позиции шкалы и элементы пазла, связанные с указанным типом игры и идентификатором пользователя,
   * и возвращает объект BonusGame с полученными позициями шкалы и элементами пазла.
   *
   * @param gameType тип игры
   * @param userId   идентификатор пользователя
   * @return объект BonusGame
   */
  public BonusGame getBonusGame(@NonNull String gameType,
                                long userId) {
    /**
     * SessionState.START.name().toLowerCase(Locale.ROOT) остается пока так. Когда entity поменяется на поле
     * с enum, надо будет убрать -> .name().toLowerCase(Locale.ROOT)
     */
    UserSession userSession = usersSessionsRepository.findBySessionState(
      userId,
      gameType,
      SessionState.START.name().toLowerCase(Locale.ROOT));

    if (Objects.isNull(userSession)) {
      return createSampleBonusGame(gameType, userId);
    }

    if (isUserSessionExpired(userSession)) {
      return BonusGame.buildBonusGameWithSessionId(userSession.getId());
    }
    usersSessionsRepository.updateSessionState(
      userSession.getId(),
      SessionState.EXPIRED.name().toLowerCase(Locale.ROOT));

    return createSampleBonusGame(gameType, userId);
  }

  private boolean isUserSessionExpired(@NonNull UserSession userSession) {
    return LocalDateTime.from(userSession.getCreateDate().toInstant())
      .plusDays(30)
      .isBefore(LocalDateTime.now());
  }

  private BonusGame createSampleBonusGame(@NonNull String gameType, long userId) {
    var scalePositionsEnrichedPuzzleItem =
      scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);
    return BonusGame.buildBonusGameWithScalePositions(scalePositionsEnrichedPuzzleItem.getScalePositionWithPuzzleItemList());
  }

}
