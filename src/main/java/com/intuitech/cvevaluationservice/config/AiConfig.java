package com.intuitech.cvevaluationservice.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.model.NoopApiKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private final AiProperties aiProperties;

    public AiConfig(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    @Bean
    public OpenAiApi openAiApi() {
        return OpenAiApi.builder()
            .baseUrl(aiProperties.getBaseUrl())
            .apiKey(new NoopApiKey())
            .build();
    }

    @Bean
    public ChatClient chatClient(OpenAiChatModel chatModel) {
        return ChatClient.builder(chatModel)
            .defaultOptions(OpenAiChatOptions.builder()
                .temperature(aiProperties.getChat().getOptions().getTemperature())
                .seed(aiProperties.getChat().getOptions().getSeed())
                .maxTokens(aiProperties.getChat().getOptions().getMaxTokens())
                .build())
            .build();
    }
}