package org.orglot.gosloto.bonus.games.config.db;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class WinnerDbConfig {
    @Bean
    @ConfigurationProperties("spring.datasource.winners")
    public DataSourceProperties winnersSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource winnersDataSource() {
        return winnersSourceProperties()
                .initializeDataSourceBuilder()
                .build();
    }

    @Qualifier("winners")
    @Bean
    public JdbcTemplate winnersJdbcTemplate(@Qualifier("winnersDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
