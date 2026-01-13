package org.orglot.gosloto.bonus.games.config.props;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@Data
@AllArgsConstructor
@NoArgsConstructor
@ConfigurationProperties(prefix = "messaging.kafka")
public class KafkaProperties {
  private String groupId;
  private String servers;
  private String schemaRegistryUrl;
  private int concurrency = 10;
  private int maxPollRecords = 10;
  private String maxPollIntervalMs = "300000";
}
