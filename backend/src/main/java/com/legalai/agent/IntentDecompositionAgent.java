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
public class IntentDecompositionAgent {

    private final LLMClient llmClient;
    private final PromptTemplates prompts;
    private final ObjectMapper objectMapper;

    public IntentResult analyze(String caseDescription, String caseType, String parties, String context) {
        log.info("[IntentDecomposition] Starting case analysis...");
        String userMessage = prompts.buildIntentPrompt(caseDescription, caseType, parties, context);

        String response = llmClient.chat(PromptTemplates.INTENT_DECOMPOSITION_SYSTEM, userMessage);
        return parseResponse(response);
    }

    private IntentResult parseResponse(String response) {
        try {
            String json = extractJson(response);
            Map<String, Object> map = objectMapper.readValue(json, new TypeReference<>() {});
            return IntentResult.builder()
                    .legalFacts((String) map.getOrDefault("legalFacts", ""))
                    .legalClaims((String) map.getOrDefault("legalClaims", ""))
                    .caseType((String) map.getOrDefault("caseType", "民事"))
                    .jurisdiction((String) map.getOrDefault("jurisdiction", ""))
                    .keyKeywords((List<String>) map.getOrDefault("keyKeywords", List.of()))
                    .searchQueries((List<String>) map.getOrDefault("searchQueries", List.of()))
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse intent response", e);
            return IntentResult.builder()
                    .legalFacts(response)
                    .legalClaims("未能解析")
                    .caseType("民事")
                    .keyKeywords(List.of())
                    .searchQueries(List.of())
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
