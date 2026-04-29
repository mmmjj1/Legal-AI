package com.legalai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResultResponse {
    private String analysisId;
    private String title;
    private String status;
    private double progress;
    private IntentResult intentResult;
    private RagResult ragResult;
    private ReasoningResult reasoningResult;
    private ComplianceResult complianceResult;
    private String finalAdvice;
    private List<StepInfo> steps;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IntentResult {
        private String legalFacts;
        private String legalClaims;
        private String caseType;
        private String jurisdiction;
        private List<String> keyKeywords;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RagResult {
        private List<RetrievedDocument> documents;
        private int totalFound;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetrievedDocument {
        private String title;
        private String category;
        private String content;
        private double similarity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReasoningResult {
        private String chainOfThought;
        private String legalAnalysis;
        private String preliminaryAdvice;
        private List<String> appliedLaws;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ComplianceResult {
        private boolean passed;
        private String validationReport;
        private List<String> issues;
        private List<String> verifiedCitations;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepInfo {
        private String agentType;
        private int stepOrder;
        private String status;
        private long durationMs;
        private String summary;
    }
}
