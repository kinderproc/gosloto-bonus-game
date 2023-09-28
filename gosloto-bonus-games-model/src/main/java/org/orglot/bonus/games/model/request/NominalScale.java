package org.orglot.bonus.games.model.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NominalScale {
    private String gameType;
    private Integer price;
    private List<Scale> scale;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Scale {
        private Integer mark;
        private Integer price;
    }
}
