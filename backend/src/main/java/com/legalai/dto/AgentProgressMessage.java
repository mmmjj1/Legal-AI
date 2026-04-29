package com.legalai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentProgressMessage {
    private String analysisId;
    private String agentType;
    private String status;
    private int currentStep;
    private int totalSteps;
    private double progress;
    private String summary;
    private LocalDateTime timestamp;
}
