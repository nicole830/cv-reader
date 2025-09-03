package com.intuitech.cvevaluationservice.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "spring.ai.openai")
public class AiProperties {

  private String baseUrl;
  private String apiKey;
  private Chat chat = new Chat();

  @Data
  public static class Chat {
    private Options options = new Options();

    @Data
    public static class Options {
      private String model;
      private Double temperature = 0.2;
      private Integer seed = 42;
      private Integer maxTokens = 2048;
    }
  }
}