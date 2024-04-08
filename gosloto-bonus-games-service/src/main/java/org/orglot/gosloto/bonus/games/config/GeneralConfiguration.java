package org.orglot.gosloto.bonus.games.config;

import org.orglot.gosloto.bonus.client.config.BonusServiceClientConfiguration;
import org.orglot.gosloto.components.log.kafka.KafkaConfig;
import org.orglot.gosloto.files.client.files.FilesFeignClient;
import org.orglot.gosloto.metrics.configurer.GoslotoMetricConfig;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

//непонятно зачем таскать столько конфигов, чтоб получить конфиги по играм
//вероятно нужно пересмотреть подход
@Import({GoslotoMetricConfig.class, KafkaConfig.class, BonusServiceClientConfiguration.class})
@Configuration
@ConfigurationPropertiesScan
@EnableConfigurationProperties
@EnableFeignClients(clients = FilesFeignClient.class)
public class GeneralConfiguration {

}
