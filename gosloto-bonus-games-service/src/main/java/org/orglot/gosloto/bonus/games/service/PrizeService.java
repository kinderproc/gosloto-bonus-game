package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.BonusGameType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrizeService {

  public static final int NO_WIN = 0;

  /**
   * Пустой список означает проигрыш
   */
  public static final List<Integer> LOSE_PRIZE = List.of();
  
  /**
   * Список с одним нулем означает выигрыш с нулевым призом
   * (например, выиграны предметы или бонусы, но не деньги)
   */
  public static final List<Integer> ZERO_WIN_PRIZE = List.of(0);
  
  private final BonusGameSettingsService bonusGameSettingsService;

  /**
   * Получение идентификаторов рандомов наград или приза
   *
   * @param game       тип игры
   * @param modeNumber номер режима
   * @param price      стоимость режима
   * @param isPrize    нужно ли получить приз
   * @return список идентификаторов рандомов
   */
  public List<Long> getRandomIds(BonusGameType game, Integer modeNumber, Integer price, boolean isPrize) {
    var modeData = bonusGameSettingsService.getModes(game).stream()
        .filter(mode -> mode.getNumber().equals(modeNumber) && mode.getPrice().equals(price))
        .findFirst()
        .orElse(null);

    if (Objects.isNull(modeData) || Objects.isNull(modeData.getRandomPrizeIds())) {
      log.warn("Null modeData or null randomPrizeId for get prize. Game {}, mode {}, price {}", game.name(), modeNumber, price);
      return null;
    }

    return isPrize ? modeData.getRandomPrizeIds() : modeData.getRandomRewardIds();
  }
  
  /**
   * Проверяет, является ли сессия выигрышной.
   * Выигрыш считается реальным, если есть хотя бы один приз > 0.
   * Список [0] (ZERO_WIN_PRIZE) не считается реальным денежным выигрышем,
   * но может означать выигрыш предметов/бонусов.
   *
   * @param prizes список призов
   * @return true если есть хотя бы один приз > 0
   */
  public static boolean isRealWin(List<Integer> prizes) {
    if (prizes == null || prizes.isEmpty()) {
      return false;
    }
    return prizes.stream().anyMatch(prize -> prize > 0);
  }
  
  /**
   * Проверяет, является ли сессия выигрышной (включая нулевой выигрыш).
   * Используется для определения, нужно ли показывать анимацию выигрыша.
   *
   * @param prizes список призов
   * @return true если есть призы (включая [0])
   */
  public static boolean hasAnyWin(List<Integer> prizes) {
    return prizes != null && !prizes.isEmpty();
  }
  
  /**
   * Проверяет, является ли список призов выигрышем с нулевым призом.
   *
   * @param prizes список призов
   * @return true если список содержит один элемент со значением 0
   */
  public static boolean isZeroWin(List<Integer> prizes) {
    return prizes != null && prizes.size() == 1 && prizes.get(0) == 0;
  }
  
  /**
   * Получает сумму призов для дебета.
   * Суммируются только положительные значения.
   *
   * @param prizes список призов
   * @return сумма положительных призов
   */
  public static int getPrizeSum(List<Integer> prizes) {
    if (prizes == null || prizes.isEmpty()) {
      return 0;
    }
    return prizes.stream()
        .filter(prize -> prize > 0)
        .mapToInt(Integer::intValue)
        .sum();
  }
}
