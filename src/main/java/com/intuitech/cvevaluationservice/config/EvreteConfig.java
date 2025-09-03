package com.intuitech.cvevaluationservice.config;

import org.evrete.KnowledgeService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EvreteConfig {

  @Bean
  public KnowledgeService knowledgeService() {
    return new KnowledgeService();
  }
}