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
public class ComplianceVerificationAgent {

    private final LLMClient llmClient;
    private final PromptTemplates prompts;
    private final ObjectMapper objectMapper;

    public ComplianceResult verify(ReasoningResult reasoningResult, RAGResult ragResult) {
        log.info("[ComplianceVerification] Starting cross-verification of legal citations...");

        String reasoningSummary =
            "法律分析结论：\n" +
            reasoningResult.getLegalAnalysis() + "\n\n" +
            "引用的法条：\n" +
            String.join("\n", reasoningResult.getAppliedLaws()) + "\n\n" +
            "初步建议：\n" +
            reasoningResult.getPreliminaryAdvice();

        String userMessage = prompts.buildCompliancePrompt(reasoningSummary, ragResult.getFormattedKnowledge());
        String response = llmClient.chat(PromptTemplates.COMPLIANCE_VERIFICATION_SYSTEM, userMessage);
        return parseResponse(response);
    }

    private ComplianceResult parseResponse(String response) {
        try {
            String json = extractJson(response);
            Map<String, Object> map = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return ComplianceResult.builder()
                    .passed((Boolean) map.getOrDefault("passed", false))
                    .validationReport((String) map.getOrDefault("validationReport", ""))
                    .issues((List<String>) map.getOrDefault("issues", List.of()))
                    .verifiedCitations((List<String>) map.getOrDefault("verifiedCitations", List.of()))
                    .corrections((List<String>) map.getOrDefault("corrections", List.of()))
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse compliance response", e);
            return ComplianceResult.builder()
                    .passed(false)
                    .validationReport("合规校验解析异常：" + response)
                    .issues(List.of("自动校验失败，建议人工复核"))
                    .verifiedCitations(List.of())
                    .corrections(List.of())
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
