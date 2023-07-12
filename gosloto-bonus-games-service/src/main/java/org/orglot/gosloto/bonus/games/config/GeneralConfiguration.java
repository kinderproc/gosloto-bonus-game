package org.orglot.gosloto.bonus.games.config;

import org.orglot.gosloto.app.model.game.model.GameSiteModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeneralConfiguration {

    @Bean
    public GameSiteModel gameSiteModel() {
        return new GameSiteModel();
    }
}
