package org.orglot.gosloto.bonus.games.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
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
    private Map<String, RuslottoPrize[]> prizes;

    public List<RuslottoPrize> prizesList(String key) {
      if (prizes == null || key == null) {
        return List.of();
      }
      var values = prizes.get(key);
      if (values == null) {
        return List.of();
      }
      return List.of(values);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RuslottoPrize(
        Integer rewardRuleId,
        Integer level,
        Integer targetCount) {

      @JsonCreator
      public RuslottoPrize(
          @JsonProperty("reward_rule_id") Integer rewardRuleId,
          @JsonProperty("level") Integer level,
          @JsonProperty("target_count") Integer targetCount) {
        this.rewardRuleId = rewardRuleId;
        this.level = level;
        this.targetCount = targetCount;
      }
    }
  }
}
