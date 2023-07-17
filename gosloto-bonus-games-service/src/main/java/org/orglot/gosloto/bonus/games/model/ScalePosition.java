package org.orglot.gosloto.bonus.games.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScalePosition {
    private long id;
    private String gameType;
    private int price;
    private int prize;
    private Map<String, String> scale;
    private int mark;

}
