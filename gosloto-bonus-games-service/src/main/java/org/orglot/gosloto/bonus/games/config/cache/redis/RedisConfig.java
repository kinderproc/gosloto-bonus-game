package org.orglot.gosloto.bonus.games.config.cache.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.starter.cache.CacheType;
import org.orglot.gosloto.starter.cache.RegistryBuilder;
import org.orglot.gosloto.starter.cache.redis.RedisOperationsRegistryBuilder;
import org.orglot.gosloto.starter.cache.redis.RedisProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;

import java.time.Duration;
import java.util.List;

@Configuration
public class RedisConfig {

  /**
   * Бин для создания всех необходимых бинов для кэшей
   *
   * @param redisProperties бин RedisProperties для передачи нужных конфигов
   * @return настроенный экземпляр CacheRegistry
   */
  @Bean
  public List<RegistryBuilder> cacheRegistry(@Autowired RedisProperties redisProperties, ObjectMapper objectMapper) {
    return List.of(new RedisOperationsRegistryBuilder.Builder()
                    .redisSerializer(new Jackson2JsonRedisSerializer<>(objectMapper
                            .getTypeFactory()
                            .constructCollectionType(List.class, ScalePositionWithPuzzleItem.class)))
                    .redisProperties(redisProperties)
                    .isHashOperations(false)
                    .name("shownPuzzleToUser")
                    .cacheType(CacheType.REDIS)
                    .build(),
            new RedisOperationsRegistryBuilder.Builder()
                    .redisSerializer(new Jackson2JsonRedisSerializer<>(UserSessionRedis.class))
                    .redisProperties(redisProperties)
                    .isHashOperations(false)
                    .name("userSessionCache")
                    .cacheType(CacheType.REDIS)
                    .build());
  }

  @Bean
  public RedisProperties redisProperties(@Autowired Environment env) {
    var host = env.getProperty("app.redis.host", "localhost");
    var port = env.getProperty("app.redis.port", Integer.class, 6379);
    var commandTimeout = env.getProperty("app.redis.commandTimeout", Duration.class, Duration.ofMillis(100));

    var redisProperties = new RedisProperties();
    redisProperties.setHost(host);
    redisProperties.setPort(port);
    redisProperties.setCommandTimeout(commandTimeout);
    return redisProperties;
  }

}
