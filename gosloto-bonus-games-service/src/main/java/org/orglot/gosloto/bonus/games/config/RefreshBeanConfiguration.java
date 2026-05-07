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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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
     * Возвращает прогресс бары для конкретного дня недели.
     */
    public List<RuslottoPrize> prizesListForDay(String key, int dayOfWeek) {
      return prizesList(key).stream()
          .filter(p -> p.level() != null)
          .collect(Collectors.groupingBy(RuslottoPrize::level))
          .values().stream()
          .flatMap(group -> chooseProgressBarForDay(group, dayOfWeek).stream())
          .toList();
    }

    private static List<RuslottoPrize> chooseProgressBarForDay(List<RuslottoPrize> bars, int dayOfWeek) {
      if (bars.get(0).level() == 1) {
        return bars;
      }
      return bars.stream()
          .filter(p -> Objects.equals(p.dayNumber(), dayOfWeek))
          .findFirst()
          .or(() -> bars.stream().filter(p -> Objects.equals(p.dayNumber(), 0)).findFirst())
          .map(List::of)
          .orElse(List.of());
    }

    @SuppressWarnings("unchecked")
    private static RuslottoPrize toPrize(Map<String, Object> map) {
      var ids = (List<Integer>) map.get("reward_rule_ids");
      return new RuslottoPrize(
          ids,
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
