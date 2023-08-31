package org.orglot.gosloto.bonus.games.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Data
@Component
public class RabbitProperties {
    @Value("${rabbit.bonus.game.buy.registration.delay}")
    private Integer registrationDelay;
    @Value("${rabbit.bonus.game.buy.purchase.delay}")
    private Integer purchaseDelay;
}
