package org.orglot.gosloto.bonus.games.config;

import io.lettuce.core.metrics.MicrometerCommandLatencyRecorder;
import io.lettuce.core.metrics.MicrometerOptions;
import io.lettuce.core.resource.ClientResources;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LettuceMetricsConfig {

    @Bean
    public ClientResources clientResources(MeterRegistry meterRegistry) {
        MicrometerOptions options = MicrometerOptions.builder().histogram(true).build();
        return ClientResources.builder()
                .commandLatencyRecorder(new MicrometerCommandLatencyRecorder(meterRegistry, options))
                .build();
    }

}

