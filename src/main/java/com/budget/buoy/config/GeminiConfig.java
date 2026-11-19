package com.budget.buoy.config;

import com.google.genai.Client;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeminiConfig {
    @Bean
    Client geminiClient(@Value("${google.api-key}") String apiKey) {
        return Client.builder().apiKey(apiKey).build();
    }
}