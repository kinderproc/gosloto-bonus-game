package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Consumable {
    private long id;
    private String name;
    private long price;
    private boolean available;
    private int weight;
    private String iconUrl;
}
