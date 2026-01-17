package com.Nexustart.Naxi_chat_service.common.config;

import com.google.genai.Client;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeminiConfig {

    @Value("${google.api.key}")
    private String apiKey;

    // Standard getters so the Service can read the properties
    @Getter
    @Value("${google.api.model-name}")
    private String modelName;

    @Getter
    @Value("${google.api.thinking-budget:0}")
    private int thinkingBudget;

    @Getter
    @Value("${naxi.system.instruction}")
    private String systemInstruction;

    @Getter
    @Value("${google.gemini.file-store-name}")
    private String fileStoreName;


    // ⭐ NEW — how many chunks to retrieve from File Search
    @Getter
    @Value("${google.gemini.top-k:20}")        // default = 20
    private int topK;

    // ⭐ NEW — temperature control (0–1) → lower = stable answers
    @Getter
    @Value("${google.gemini.temperature:0.2}") // default = 0.2
    private double temperature;

    // ⭐ NEW — control output length (optional)
    @Getter
    @Value("${google.gemini.max-output-tokens:2048}")
    private int maxOutputTokens;


    // The Client itself is still a Bean because it's heavy/expensive to create
    @Bean
    public Client geminiClient() {
        return Client.builder()
                .apiKey(apiKey)
                .build();
    }
}