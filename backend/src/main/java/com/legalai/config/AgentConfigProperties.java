package com.legalai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "legal-ai.agent")
public class AgentConfigProperties {
    private Integer maxRetries = 2;
    private Integer timeoutSeconds = 60;
    private Integer websocketBufferSize = 65536;
}
