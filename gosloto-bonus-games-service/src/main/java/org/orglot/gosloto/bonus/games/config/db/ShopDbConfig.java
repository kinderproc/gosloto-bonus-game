package org.orglot.gosloto.bonus.games.config.db;

import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequestRepoitory;
import org.orglot.gosloto.app.model.shop.games.instant.request.InstantPlayRequestRepoitoryImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class ShopDbConfig {
    @Bean
    @ConfigurationProperties("spring.datasource.shop")
    public DataSourceProperties shopSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource shopDataSource() {
        return shopSourceProperties()
                .initializeDataSourceBuilder()
                .build();
    }

    @Bean
    public JdbcTemplate shopJdbcTemplate(@Qualifier("shopDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public InstantPlayRequestRepoitory instantPlayRequestRepoitory(@Autowired @Qualifier("shopJdbcTemplate") JdbcTemplate jdbcTemplate) {
        var ipr = new InstantPlayRequestRepoitoryImpl();
        ipr.setJdbcTemplate(jdbcTemplate);
        return ipr;
    }
}
