package com.intuitech.cvevaluationservice.config;

import com.intuitech.cvevaluationservice.properties.AiProperties;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.NoopApiKey;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Wires the OpenAI-compatible client that points at a local Ollama instance.
 *
 * <p>The HTTP client is built with explicit connect/read timeouts: without them a stalled
 * Ollama process parks a Tomcat worker thread indefinitely.
 */
@Configuration
public class AiConfig {

  private final AiProperties aiProperties;

  public AiConfig(AiProperties aiProperties) {
    this.aiProperties = aiProperties;
  }

  @Bean
  public OpenAiApi openAiApi() {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Duration.ofSeconds(aiProperties.getConnectTimeoutSeconds()));
    requestFactory.setReadTimeout(Duration.ofSeconds(aiProperties.getReadTimeoutSeconds()));

    RestClient.Builder restClientBuilder = RestClient.builder()
        .requestFactory(requestFactory);

    return OpenAiApi.builder()
        .baseUrl(aiProperties.getBaseUrl())
        .apiKey(new NoopApiKey())
        .restClientBuilder(restClientBuilder)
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
