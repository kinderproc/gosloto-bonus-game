package org.orglot.gosloto.bonus.games.config.cache.redis.properties;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConstructorBinding;

import java.time.Duration;

@Data
@AllArgsConstructor
@ConstructorBinding
@ConfigurationProperties(prefix = "app.redis")
public class RedisProps {
  private final String keyPrefix;
  private final Duration ttl;

}
