package com.legalai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "legal-ai.llm")
public class LLMConfigProperties {
    private String apiKey;
    private String baseUrl = "https://api.openai.com";
    private String model = "gpt-4";
    private Double temperature = 0.3;
    private Integer maxTokens = 4096;
    private Integer timeoutSeconds = 120;
}
