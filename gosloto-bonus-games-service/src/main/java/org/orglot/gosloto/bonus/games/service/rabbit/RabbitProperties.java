package org.orglot.gosloto.bonus.games.service.rabbit;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
public class RabbitProperties {
    @Value("${rabbit.bonus.game.buy.registration.delay}")
    private Integer registrationDelay;
    @Value("${rabbit.bonus.game.buy.purchase.delay}")
    private Integer purchaseDelay;
}
