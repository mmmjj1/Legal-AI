package com.legalai.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReasoningResult {
    private String chainOfThought;
    private String legalAnalysis;
    private String preliminaryAdvice;
    private List<String> appliedLaws;
    private String riskAssessment;
    private String riskDescription;
    private List<String> recommendedActions;
}
