package org.orglot.gosloto.bonus.games.config;

import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.hibernate.dialect.PostgreSQL94Dialect;
import org.orglot.gosloto.app.model.draw.Draw;
import org.orglot.gosloto.app.model.shop.payment.config.PaymentType;
import org.orglot.gosloto.app.model.user.GUser;
import org.orglot.gosloto.app.model.user.ban.BanItem;
import org.orglot.gosloto.app.model.user.email.ChangeEmailAttempt;
import org.orglot.gosloto.app.model.utils.db.HibernateAnnotationSessionFactoryBean;
import org.orglot.gosloto.components.entity.image.Image;
import org.orglot.gosloto.components.entity.image.ImageResize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.hibernate5.HibernateTemplate;
import org.springframework.orm.hibernate5.HibernateTransactionManager;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;
import org.springframework.orm.hibernate5.support.OpenSessionInViewInterceptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.AsyncWebRequestInterceptor;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import javax.sql.DataSource;

@Configuration
@RequiredArgsConstructor
public class HibernateConfig {
    @Bean
    LocalSessionFactoryBean sessionFactory(DataSource mainDataSource) {
        var sessionFactoryBean = new HibernateAnnotationSessionFactoryBean();
        sessionFactoryBean.setDataSource(mainDataSource);

        var hiberProps = new Properties();
        hiberProps.put("hibernate.dialect", PostgreSQL94Dialect.class.getName());
        //    java.lang.ClassNotFoundException: org.hibernate.cache.TimestampsRegion
        hiberProps.put("hibernate.cache.region.factory_class", "org.hibernate.cache.ehcache.SingletonEhCacheRegionFactory");
        hiberProps.put("hibernate.hbm2ddl.auto", "none");
        hiberProps.put("net.sf.ehcache.configurationResourceName", "/ehcache.xml");
        hiberProps.put("hibernate.generate_statistics", false);
        hiberProps.put("hibernate.showsql", false);
        hiberProps.put("hibernate.use_outer_join", false);
        hiberProps.put("hibernate.cache.use_query_cache", true);
        hiberProps.put("hibernate.cache.use_second_level_cache", true);

        sessionFactoryBean.setHibernateProperties(hiberProps);

        var additionalEntities = List.of(
                Draw.class,
                Image.class,
                ImageResize.class,
                BanItem.class,
                GUser.class
        );

        sessionFactoryBean.setAdditionalEntities(additionalEntities);
        return sessionFactoryBean;
    }

    @Bean
    HibernateTransactionManager transactionManager(SessionFactory sessionFactory) {
        return new HibernateTransactionManager(sessionFactory);
    }

    @Bean
    OpenSessionInViewInterceptor openHibernateSessionInViewInterceptor(SessionFactory sessionFactory) {
        var openSessionInViewInterceptor = new OpenSessionInViewInterceptor();
        openSessionInViewInterceptor.setSessionFactory(sessionFactory);
        return openSessionInViewInterceptor;
    }

    @Bean
    HibernateTemplate hibernateTemplate(SessionFactory sessionFactory) {
        var template = new HibernateTemplate(sessionFactory);
        template.setCheckWriteOperations(false);
        return template;
    }

    @Bean
    TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        return new TransactionTemplate(transactionManager);
    }
}
