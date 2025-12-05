package org.orglot.gosloto.bonus.games.config;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.resource.ClientResources;
import org.orglot.gosloto.starter.cache.CacheType;
import org.orglot.gosloto.starter.cache.RegistryBuilder;
import org.orglot.gosloto.starter.cache.local.LocalCacheProperties;
import org.orglot.gosloto.starter.cache.local.LocalCacheRegistryBuilder;
import org.orglot.gosloto.starter.cache.redis.RedisProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

@Configuration
public class PuzzleCacheConfig {

    @Bean
    public RedisProperties puzzleRedisProperties(@Autowired Environment env) {
        var host = env.getProperty("gosloto.redis.host");
        var port = env.getProperty("gosloto.redis.port", Integer.class, 6379);
        var db = env.getProperty("gosloto.redis.db", Integer.class, 7);
        var commandTimeout = env.getProperty("gosloto.redis.commandTimeout", Duration.class, Duration.ofMillis(100));

        var redisProperties = new RedisProperties();
        redisProperties.setHost(host);
        redisProperties.setPort(port);
        redisProperties.setDatabase(db);
        redisProperties.setCommandTimeout(commandTimeout);
        return redisProperties;
    }

    @Bean
    public List<RegistryBuilder> puzzleCacheRegistry(@Autowired LocalCacheProperties localCacheProperties) {
        return List.of(
                new LocalCacheRegistryBuilder.Builder()
                        .localCacheProperties(localCacheProperties)
                        .name("puzzleItemsCache")
                        .cacheType(CacheType.CONCURRENT_HASH_MAP)
                        .build(),
                new LocalCacheRegistryBuilder.Builder()
                        .localCacheProperties(localCacheProperties)
                        .name("puzzleItemsCountCache")
                        .cacheType(CacheType.CONCURRENT_HASH_MAP)
                        .build(),
                new LocalCacheRegistryBuilder.Builder()
                        .localCacheProperties(localCacheProperties)
                        .name("puzzleCache")
                        .cacheType(CacheType.CONCURRENT_HASH_MAP)
                        .build()
        );
    }

    @Bean
    public ReactiveRedisConnectionFactory puzzleRedisConnectionFactory(
            @Autowired RedisProperties puzzleRedisProperties,
            @Autowired(required = false) ClientResources clientResources
    ) {
        var lettuceClientConfiguration = LettuceClientConfiguration.builder()
                .clientOptions(ClientOptions.builder().autoReconnect(true).build())
                .commandTimeout(puzzleRedisProperties.getCommandTimeout())
                .clientResources(Objects.nonNull(clientResources) ? clientResources : ClientResources.builder().build())
                .build();

        var connectionFactory = new LettuceConnectionFactory(
            new RedisStandaloneConfiguration(
                puzzleRedisProperties.getHost(),
                puzzleRedisProperties.getPort()
            ),
            lettuceClientConfiguration);
        connectionFactory.setValidateConnection(false);
        return connectionFactory;
    }

    @Bean
    public ReactiveRedisTemplate<String, String> puzzleRedisTemplate(
            ReactiveRedisConnectionFactory puzzleRedisConnectionFactory) {
        
        RedisSerializationContext.RedisSerializationContextBuilder<String, String> builder =
                RedisSerializationContext.newSerializationContext(new StringRedisSerializer());

        var serializationContext = builder.value(new StringRedisSerializer()).build();

        return new ReactiveRedisTemplate<>(puzzleRedisConnectionFactory, serializationContext);
    }

}
