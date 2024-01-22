package org.orglot.gosloto.bonus.games.config;

import org.orglot.gosloto.app.model.shop.games.instant.createsession.mq.CreateSessionMessage;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayMessage;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayPublisher;
import org.orglot.gosloto.app.model.shop.games.instant.request.mq.InstantPlayPublisherImpl;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizeMessage;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizePublisher;
import org.orglot.gosloto.app.model.shop.games.instant.transfer.mq.TransferBonusGamePrizePublisherImpl;
import org.orglot.gosloto.bonus.games.service.rabbit.CreateSessionListener;
import org.orglot.gosloto.model.notification.NotificationPublisher;
import org.orglot.gosloto.model.notification.NotificationPublisherImpl;
import org.orglot.gosloto.mq.message.MessageRegistry;
import org.orglot.gosloto.mq.rabbit.RabbitConfiguration;
import org.orglot.gosloto.mq.rabbit.RabbitMessageListenerAdapter;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Map;

@Import(RabbitConfiguration.class)
@Configuration
public class MqConfiguration {
    @Value("${rabbit.client.name}")
    private String clientName;

    @Bean
    public List<MessageRegistry> mqCodecs() {
       return List.of(() ->
               Map.of(InstantPlayMessage.TYPE_NAME, InstantPlayMessage.class,
                       TransferBonusGamePrizeMessage.TYPE_NAME, TransferBonusGamePrizeMessage.class,
                       CreateSessionMessage.TYPE_NAME, CreateSessionMessage.class)
       );
    }

    @Bean
    public InstantPlayPublisher instantPlayPublisher() {
        return new InstantPlayPublisherImpl();
    }

    @Bean(destroyMethod = "stop")
    public RabbitMessageListenerAdapter createSessionConsumer(
            @Value("${rabbit.bonus.game.create.session.thread:10}") Integer threads,
            CreateSessionListener listener,
            @Autowired ConnectionFactory connectionFactory) {
        var rmla = new RabbitMessageListenerAdapter();
        rmla.setThreads(threads);
        rmla.setConnectionFactory(connectionFactory);
        rmla.setClientName(clientName);
        rmla.setListener(listener);
        rmla.setExchange(CreateSessionMessage.TYPE_NAME);
        rmla.setPersistent(true);
        return rmla;
    }

    @Bean(name = "notificationPublisher")
    public NotificationPublisher notificationPublisher() {
        return new NotificationPublisherImpl();
    }

    @Bean
    public TransferBonusGamePrizePublisher transferBonusGamePrizePublisher() {
        return new TransferBonusGamePrizePublisherImpl();
    }
}
