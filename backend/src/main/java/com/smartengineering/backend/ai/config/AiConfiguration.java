package com.smartengineering.backend.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@Profile("!roadmap")
@EnableConfigurationProperties(GeminiProperties.class)
@EnableScheduling
public class AiConfiguration {

    @Bean
    public HttpClient geminiHttpClient(GeminiProperties properties) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(
                        Math.min(10, properties.getTimeoutSeconds())))
                .build();
    }

    @Bean
    public ObjectMapper aiObjectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }
}
