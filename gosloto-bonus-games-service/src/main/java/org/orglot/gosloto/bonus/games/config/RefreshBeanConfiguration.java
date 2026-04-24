package org.orglot.gosloto.bonus.games.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import org.orglot.gosloto.bonus.games.model.prize.BonusGameRandoms;
import org.orglot.gosloto.starter.config.RefreshBean;
import org.orglot.gosloto.starter.config.RefreshBeanProperty;
import org.orglot.gosloto.starter.config.RefreshObject;
import org.orglot.gosloto.starter.config.dictionaries.DictionaryConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Configuration
@Import(DictionaryConfiguration.class)
public class RefreshBeanConfiguration {

  @Bean
  public RandomConfigsBean cmsLotteriesBean() {
    return new RandomConfigsBean();
  }

  @Bean
  public BingoStepProgressBarBean bingoStepProgressBarBean() {
    return new BingoStepProgressBarBean();
  }

  @Getter
  @RefreshBean
  public static class RandomConfigsBean implements RefreshObject {
    @RefreshBeanProperty(name = "bonus_game_randoms")
    private BonusGameRandoms randoms;
  }

  @Getter
  @RefreshBean
  public static class BingoStepProgressBarBean implements RefreshObject {

    @RefreshBeanProperty(name = "bingo_step_progress_bar")
    private Map<String, List<Map<String, Object>>> prizes;

    public List<RuslottoPrize> prizesList(String key) {
      if (prizes == null || key == null) {
        return List.of();
      }
      var values = prizes.get(key);
      if (values == null) {
        return List.of();
      }
      return values.stream()
          .map(BingoStepProgressBarBean::toPrize)
          .toList();
    }

    /**
     * Возвращает прогресс бары для конкретного дня недели
     */
    public List<RuslottoPrize> prizesListForDay(String key, int dayOfWeek) {
      var all = prizesList(key);
      List<RuslottoPrize> result = new ArrayList<>();
      var isDayWeek = dayOfWeek == 3 || dayOfWeek == 7;
      for (var prize : all) {
        if (prize.level() != null && prize.level() == 1) {
          result.add(prize);
          continue;
        }
        Integer dayNumber = prize.dayNumber();
        if (isDayWeek && Objects.equals(dayNumber, dayOfWeek)) {
          result.add(prize);
        } else if (!isDayWeek && Objects.equals(dayNumber, 0)) {
          result.add(prize);
        }
      }
      return result;
    }

    @SuppressWarnings("unchecked")
    private static RuslottoPrize toPrize(Map<String, Object> map) {
      Object ids = map.get("reward_rule_ids");
      List<Integer> rewardRuleIds = ids instanceof List ? (List<Integer>) ids : List.of();
      return new RuslottoPrize(
          rewardRuleIds,
          (Integer) map.get("level"),
          (Integer) map.get("target_count"),
          (Integer) map.get("multiplayer"),
          (Integer) map.get("day_number")
      );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RuslottoPrize(
        List<Integer> rewardRuleIds,
        Integer level,
        Integer targetCount,
        Integer multiplayer,
        Integer dayNumber) {

      public Integer rewardRuleIdMove() {
        return rewardRuleIds != null && !rewardRuleIds.isEmpty() ? rewardRuleIds.get(0) : null;
      }

      public Integer rewardRuleIdPrize() {
        return rewardRuleIds != null && rewardRuleIds.size() > 1 ? rewardRuleIds.get(1) : null;
      }
    }
  }
}
