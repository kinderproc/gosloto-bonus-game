package org.orglot.gosloto.bonus.games.config;

import org.orglot.gosloto.app.model.draw.DrawService;
import org.orglot.gosloto.app.model.draw.caching.CachingDrawServiceImpl;
import org.orglot.gosloto.app.model.draw.future.FutureDrawRepository;
import org.orglot.gosloto.app.model.draw.future.FutureDrawRepositoryImpl;
import org.orglot.gosloto.app.model.utils.DrawFetcher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.hibernate5.HibernateTemplate;

@Configuration
public class DrawConfig {

    @Bean
    public DrawService drawService(HibernateTemplate hibernateTemplate, JdbcTemplate mainJdbcTemplate) {
        var drawService = new CachingDrawServiceImpl();
        drawService.setJdbcTemplate(mainJdbcTemplate);
        drawService.setHibernateTemplate(hibernateTemplate);
        return drawService;
    }

    @Bean
    public FutureDrawRepository futureDrawRepository(@Qualifier("main") JdbcTemplate jdbcTemplate) {
        FutureDrawRepositoryImpl futureDrawRepository = new FutureDrawRepositoryImpl();
        futureDrawRepository.setJdbcTemplate(jdbcTemplate);
        return futureDrawRepository;
    }

    @Bean
    public DrawFetcher drawFetcher(DrawService drawService, FutureDrawRepository futureDrawRepository) {
        return new DrawFetcher(drawService, futureDrawRepository);
    }
}
