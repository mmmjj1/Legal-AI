package com.legalai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "legal-ai.rag")
public class RAGConfigProperties {
    private String embeddingModel = "text-embedding-ada-002";
    private Integer topK = 5;
    private Double similarityThreshold = 0.7;
}
