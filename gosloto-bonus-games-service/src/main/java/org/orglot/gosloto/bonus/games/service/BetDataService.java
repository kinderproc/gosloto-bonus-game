package org.orglot.gosloto.bonus.games.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.BetParseException;
import org.orglot.gosloto.bonus.games.model.Mode;
import org.orglot.gosloto.bonus.games.service.strategy.model.BetCoupon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

@Slf4j
@UtilityClass
public class BetDataService {
  public static final TypeReference<HashMap<String, String>> BET_DATA_TYPE_REF = new TypeReference<HashMap<String, String>>() {
  };

  public static final String PRICE = "price";
  public static final String INDEX_PRICE = "indexPrice";
  public static final String MODE = "mode";
  public static final String MULTIPLIER = "multiplier";
  public static final Integer DEFAULT_PRICE = 0;

  public static final ObjectMapper mapper = new ObjectMapper();
  public static final String COUPONS = "coupons";

  /**
   * Формируется json из данных по сессии, необходимых для сохранения в базе и использования их на следующих этапах
   * жизненного цикла сессии
   *
   * @param mode       номер режима
   * @param price      идентификатор цены
   * @param indexPrice порядковый номер стоимости из списка всех стоимостей игры
   * @return string json
   */
  public static String toJsonBetData(Integer mode, Integer price, Integer indexPrice) {
    Map<String, String> bet = new HashMap<>();
    bet.put(MODE, mode.toString());
    bet.put(PRICE, price.toString());
    bet.put(INDEX_PRICE, indexPrice.toString());
    try {
      return mapper.writeValueAsString(bet);
    } catch (JsonProcessingException e) {
      log.error("Error when parse bet to json: mode {}, price {}", mode, price);
      throw new BetParseException();
    }
  }

  /**
   * Формируется json из данных по сессии для игры Нарды,
   * необходимых для сохранения в базе и использования их на следующих этапах
   * жизненного цикла сессии
   *
   * @param mode       номер режима
   * @param price      идентификатор цены
   * @param indexPrice порядковый номер стоимости из списка всех стоимостей игры
   * @param coupons    данные по билетам
   * @return string json
   */
  public static String toNardsJsonBetData(Integer mode,
                                          Integer price,
                                          Integer indexPrice,
                                          Integer multiplier,
                                          List<BetCoupon> coupons) {
    Map<String, Object> bet = new HashMap<>();
    bet.put(MODE, mode.toString());
    bet.put(PRICE, price.toString());
    bet.put(INDEX_PRICE, indexPrice.toString());
    bet.put(MULTIPLIER, multiplier);
    bet.put(COUPONS, coupons);
    try {
      return mapper.writeValueAsString(bet);
    } catch (JsonProcessingException e) {
      log.error("Error when parse bet to json for Nards: mode {}, price {}", mode, price);
      throw new BetParseException();
    }
  }

  public static <T> T fromJsonBetData(String betData, TypeReference<T> typeRef) {
    try {
      return mapper.readValue(betData, typeRef);
    } catch (JsonProcessingException e) {
      log.error("Error when parse bet from json: betdata {}", betData);
      throw new BetParseException();
    }
  }

  public Integer getBetPrice(Map<String, String> bet, List<Mode> mode) {
    if (Objects.nonNull(bet.get(INDEX_PRICE))) {
      var indexPrice = Integer.parseInt(bet.get(INDEX_PRICE));
      var sortedPrice = mode
          .stream()
          .sorted((o1, o2) -> {
            Integer modeAndPrice1 = Integer.parseInt(String.valueOf(o1.getNumber() + o1.getPrice()));
            Integer modeAndPrice2 = Integer.parseInt(String.valueOf(o2.getNumber() + o2.getPrice()));
            return modeAndPrice1.compareTo(modeAndPrice2);
          }).map(Mode::getPrice).toList();
      return IntStream.range(0, sortedPrice.size())
          .filter(i -> indexPrice == i)
          .map(sortedPrice::get)
          .findFirst()
          .orElse(0);
    } else if (Objects.nonNull(bet.get(PRICE))) {
      return Integer.parseInt(bet.get(PRICE));
    } else {
      return DEFAULT_PRICE;
    }
  }
}
