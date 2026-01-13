package org.orglot.gosloto.bonus.games.model.kafka;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PuzzleUpdateMessage {

  /**
   * Идентификатор пользователя, у которого изменились пазлы
   */
  @JsonProperty("userId")
  private Long userId;

  /**
   * Список идентификаторов фрагментов пазла, которые были затронуты (добавлены или удалены)
   */
  @JsonProperty("items")
  private List<Long> items;

  /**
   * Тип действия с пазлами ("ADDED" - добавление, "REMOVED" - удаление)
   */
  @JsonProperty("action")
  private String action;

}
