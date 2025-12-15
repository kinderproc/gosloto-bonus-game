package org.orglot.gosloto.bonus.games.properties;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Duration;

@Getter
@AllArgsConstructor
public class RedisConfigProperties {
  private final String host;
  private final Integer port;
  private final Duration commandTimeout;
  private final Duration connectTimeout;
  private final Duration shutdownTimeout;
  private final Boolean autoReconnect;
  private final Boolean validateConnection;
  private final Integer db;
  private final Boolean shareNativeConnection;
}
