package org.orglot.gosloto.bonus.games.config;

import org.orglot.gosloto.app.model.config.DefaultSiteConfigService;
import org.orglot.gosloto.app.model.config.SiteConfigService;
import org.orglot.gosloto.app.model.draw.DefaultDrawService;
import org.orglot.gosloto.app.model.draw.DrawService;
import org.orglot.gosloto.app.model.game.config.DefaultGameConfig;
import org.orglot.gosloto.app.model.game.model.GameSiteModel;
import org.orglot.gosloto.app.model.shop.games.winner.WinnerConfiguration;
import org.orglot.gosloto.app.model.ticket.configuration.TicketConfiguration;
import org.orglot.gosloto.app.model.ticket.waiting.WaitingTicketConfiguration;
import org.orglot.gosloto.app.model.utils.DrawFetcher;
import org.orglot.gosloto.app.model.utils.SiteSettings;
import org.orglot.gosloto.commons.utils.DefaultProfileManager;
import org.orglot.gosloto.commons.utils.ProfileManager;
import org.orglot.gosloto.draw.client.config.DrawClientConfig;
import org.orglot.gosloto.files.client.files.FilesFeignClient;
import org.orglot.gosloto.metrics.configurer.GoslotoMetricConfig;
import org.orglot.gosloto.model.invoice.repository.InvoiceRepositoryConfiguration;
import org.orglot.gosloto.payout.client.reactive.config.PayoutReactiveClientConfiguration;
import org.orglot.gosloto.purchase.client.config.PurchaseClientConfig;
import org.orgloto.gosloto.global.model.client.GlobalModelClientConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.hibernate5.HibernateTemplate;

//непонятно зачем таскать столько конфигов, чтоб получить конфиги по играм
//вероятно нужно пересмотреть подход
@Import({GlobalModelClientConfiguration.class, PurchaseClientConfig.class, InvoiceRepositoryConfiguration.class,
        TicketConfiguration.class, WinnerConfiguration.class, DrawClientConfig.class,
        WaitingTicketConfiguration.class, GoslotoMetricConfig.class, PayoutReactiveClientConfiguration.class})
@Configuration
@ConfigurationPropertiesScan
@EnableConfigurationProperties
@EnableFeignClients(clients = FilesFeignClient.class)
public class GeneralConfiguration {

    @Bean
    public ProfileManager defaultProfileManager() {
        return new DefaultProfileManager();
    }

    @Bean
    public SiteSettings siteSettings() {
        return new SiteSettings();
    }

    @Bean
    public GameSiteModel gameSiteModel() {
        return new GameSiteModel();
    }

    @Bean
    public SiteConfigService siteConfigService(@Autowired @Qualifier("mainJdbcTemplate") JdbcTemplate jdbcTemplate,
                                               @Autowired Environment environment) {
        return new DefaultSiteConfigService(jdbcTemplate, environment);
    }

    @Bean
    DefaultGameConfig defaultGameConfig() {
        return new DefaultGameConfig();
    }

    @Bean
    DrawFetcher drawFetcher(DrawService drawService) {
        return new DrawFetcher(drawService);
    }

    @Bean
    DrawService drawService(HibernateTemplate hibernateTemplate, JdbcTemplate mainJdbcTemplate) {
        var drawService = new DefaultDrawService();
        drawService.setJdbcTemplate(mainJdbcTemplate);
        drawService.setHibernateTemplate(hibernateTemplate);
        return drawService;
    }

}
