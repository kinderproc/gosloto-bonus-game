package org.orglot.gosloto.bonus.games.config;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@EnableConfigurationProperties
@ConfigurationPropertiesScan
@Import(org.gosloto.ticket.client.config.TicketServiceClientConfiguration.class)
public class TicketConfiguration {
}
