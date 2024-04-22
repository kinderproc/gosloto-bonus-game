package org.orglot.gosloto.bonus.games.properties;

import lombok.Data;

@Data
public class PrizeRule {
    private Integer mode;
    private Integer price;
    private Integer prize;
    private Integer intervalBegin;
    private Integer intervalEnd;
}
