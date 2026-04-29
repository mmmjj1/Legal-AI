package com.legalai.agent;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legalai.llm.LLMClient;
import com.legalai.llm.PromptTemplates;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class LegalReasoningAgent {

    private final LLMClient llmClient;
    private final PromptTemplates prompts;
    private final ObjectMapper objectMapper;

    public ReasoningResult reason(IntentResult intentResult, RAGResult ragResult) {
        log.info("[LegalReasoning] Starting chain-of-thought legal reasoning...");

        String userMessage = prompts.buildReasoningPrompt(
                intentResult.getLegalFacts(),
                intentResult.getLegalClaims(),
                ragResult.getFormattedKnowledge(),
                intentResult.getCaseType()
        );

        String response = llmClient.chat(PromptTemplates.LEGAL_REASONING_SYSTEM, userMessage);
        return parseResponse(response);
    }

    private ReasoningResult parseResponse(String response) {
        try {
            String json = extractJson(response);
            Map<String, Object> map = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return ReasoningResult.builder()
                    .chainOfThought((String) map.getOrDefault("chainOfThought", ""))
                    .legalAnalysis((String) map.getOrDefault("legalAnalysis", ""))
                    .preliminaryAdvice((String) map.getOrDefault("preliminaryAdvice", ""))
                    .appliedLaws((List<String>) map.getOrDefault("appliedLaws", List.of()))
                    .riskAssessment((String) map.getOrDefault("riskAssessment", "medium"))
                    .riskDescription((String) map.getOrDefault("riskDescription", ""))
                    .recommendedActions((List<String>) map.getOrDefault("recommendedActions", List.of()))
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse reasoning response", e);
            return ReasoningResult.builder()
                    .chainOfThought(response)
                    .legalAnalysis("Parse failed")
                    .preliminaryAdvice(response)
                    .appliedLaws(List.of())
                    .riskAssessment("high")
                    .riskDescription("Automated analysis anomaly, manual review recommended")
                    .recommendedActions(List.of("Please consult a professional lawyer"))
                    .build();
        }
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }
}
