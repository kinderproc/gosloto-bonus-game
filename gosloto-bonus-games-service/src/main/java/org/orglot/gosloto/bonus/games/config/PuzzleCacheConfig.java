package org.orglot.gosloto.bonus.games.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.orglot.gosloto.bonus.games.properties.RedisConfigProperties;
import org.orglot.gosloto.starter.cache.CacheType;
import org.orglot.gosloto.starter.cache.RegistryBuilder;
import org.orglot.gosloto.starter.cache.local.LocalCacheProperties;
import org.orglot.gosloto.starter.cache.local.LocalCacheRegistryBuilder;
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
public class PuzzleCacheConfig {
  private static final long BONUS_GAME_DICTIONARY_CACHE_TTL_MS = 600_000L;

  @Bean
  public RedisConfigProperties redisConfigProperties(@Autowired Environment env) {
    var host = env.getProperty("gosloto.redis.host", "tifa-site-c4-redis-db1.stoloto.su");
    var port = env.getProperty("gosloto.redis.port", Integer.class, 6379);
    var commandTimeout = env.getProperty("gosloto.redis.commandTimeout", Duration.class, Duration.ofMillis(2000));
    var connectTimeout = env.getProperty("gosloto.redis.connectTimeout", Duration.class, Duration.ofMillis(1000));
    var shutdownTimeout = env.getProperty("gosloto.redis.shutdownTimeout", Duration.class, Duration.ofMillis(100));
    var autoReconnect = env.getProperty("gosloto.redis.autoReconnect", Boolean.class, true);
    var validateConnection = env.getProperty("gosloto.redis.validateConnection", Boolean.class, false);
    var db = env.getProperty("gosloto.redis.db", Integer.class, 7);
    var shareNativeConnection = env.getProperty("gosloto.redis.shareNativeConnection", Boolean.class, true);

    return new RedisConfigProperties(host, port, commandTimeout, connectTimeout,
        shutdownTimeout, autoReconnect, validateConnection, db, shareNativeConnection);
  }

  @Bean
  public RedisProperties redisProperties(@Autowired RedisConfigProperties config) {
    var redisProperties = new RedisProperties();
    redisProperties.setHost(config.getHost());
    redisProperties.setPort(config.getPort());
    redisProperties.setCommandTimeout(config.getCommandTimeout());
    redisProperties.setDatabase(config.getDb());
    return redisProperties;
  }

  @Bean
  public List<RegistryBuilder> bonusGameDictionaryCacheRegistry() {
    // FIXME: Быстрое решение для снижения нагрузки. Корректный вариант - вынести эти настройки в refresh bean.
    // FIXME: Задача для принятия решения по поводу выноса конфигураций в refresh beans - STLT-39666
    var cacheProperties = new LocalCacheProperties();
    cacheProperties.setTTL(BONUS_GAME_DICTIONARY_CACHE_TTL_MS);
    return List.of(
        new LocalCacheRegistryBuilder.Builder()
            .localCacheProperties(cacheProperties)
            .name("paymentRuleCache")
            .cacheType(CacheType.LOCAL)
            .build(),
        new LocalCacheRegistryBuilder.Builder()
            .localCacheProperties(cacheProperties)
            .name("consumableByIdCache")
            .cacheType(CacheType.LOCAL)
            .build(),
        new LocalCacheRegistryBuilder.Builder()
            .localCacheProperties(cacheProperties)
            .name("consumablesByGameTypeCache")
            .cacheType(CacheType.LOCAL)
            .build()
    );
  }

    @Bean
    public List<RegistryBuilder> puzzleCacheRegistry(@Autowired LocalCacheProperties localCacheProperties,
                                                     @Autowired RedisProperties redisProperties,
                                                     ObjectMapper om) {
      var stringSer = new Jackson2JsonRedisSerializer<>(String.class);
      stringSer.setObjectMapper(om);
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
                        .build(),
                new RedisOperationsRegistryBuilder.Builder()
                        .redisProperties(redisProperties)
                        .redisSerializer(stringSer)
                        .isHashOperations(false)
                        .name("puzzleRedisTemplate")
                        .cacheType(CacheType.REDIS)
                        .build(),
                new RedisOperationsRegistryBuilder.Builder()
                        .redisProperties(redisProperties)
                        .redisSerializer(stringSer)
                        .isHashOperations(false)
                        .name("visualisationRedisTemplate")
                        .cacheType(CacheType.REDIS)
                        .build()

        );
    }
}
