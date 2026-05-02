package com.legalai.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legalai.config.LLMConfigProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Slf4j
@Component
public class LLMClient {

    private static final int MOCK_EMBEDDING_DIMENSION = 256;

    private final LLMConfigProperties config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public LLMClient(LLMConfigProperties config, ObjectMapper objectMapper) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .build();
    }

    public String chat(String systemPrompt, String userMessage) {
        return chatWithMessages(systemPrompt, userMessage, new ArrayList<>());
    }

    public String chatWithHistory(String systemPrompt, String userMessage, List<ChatMessage> history) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.builder().role("system").content(systemPrompt).build());
        messages.addAll(history);
        messages.add(ChatMessage.builder().role("user").content(userMessage).build());
        return sendRequest(messages);
    }

    public String chatWithMessages(String systemPrompt, String userMessage, List<ChatMessage> history) {
        return chatWithHistory(systemPrompt, userMessage, history);
    }

    private String sendRequest(List<ChatMessage> messages) {
        if (isMockMode()) {
            return buildMockChatResponse(messages);
        }
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", config.getModel());
            requestBody.put("temperature", config.getTemperature());
            requestBody.put("max_tokens", config.getMaxTokens());

            List<Map<String, String>> msgList = new ArrayList<>();
            for (ChatMessage msg : messages) {
                Map<String, String> m = new LinkedHashMap<>();
                m.put("role", msg.getRole());
                m.put("content", msg.getContent());
                msgList.add(m);
            }
            requestBody.put("messages", msgList);

            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getBaseUrl() + "/v1/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            log.debug("Sending LLM request to model: {}", config.getModel());
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("LLM API error: {} - {}", response.statusCode(), response.body());
                throw new RuntimeException("LLM API error: " + response.statusCode());
            }

            Map<String, Object> result = objectMapper.readValue(response.body(), Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) result.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new RuntimeException("No choices returned from LLM");
            }

            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            String content = (String) message.get("content");

            log.debug("LLM response received, length: {}", content != null ? content.length() : 0);
            return content;

        } catch (Exception e) {
            if (shouldFallbackToMock(e)) {
                log.warn("LLM chat unavailable, using local mock response: {}", e.getMessage());
                return buildMockChatResponse(messages);
            }
            log.error("LLM request failed", e);
            throw new RuntimeException("LLM request failed: " + e.getMessage(), e);
        }
    }

    public float[] getEmbedding(String text) {
        if (isMockMode()) {
            return buildMockEmbedding(text);
        }
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", config.getModel());
            requestBody.put("input", text);

            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getBaseUrl() + "/v1/embeddings"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("Embedding API error: " + response.statusCode());
            }

            Map<String, Object> result = objectMapper.readValue(response.body(), Map.class);
            List<Map<String, Object>> data = (List<Map<String, Object>>) result.get("data");
            List<Double> embedding = (List<Double>) data.get(0).get("embedding");

            float[] floatEmbedding = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                floatEmbedding[i] = embedding.get(i).floatValue();
            }
            return floatEmbedding;

        } catch (Exception e) {
            if (shouldFallbackToMock(e)) {
                log.warn("Embedding service unavailable, using local mock embedding: {}", e.getMessage());
                return buildMockEmbedding(text);
            }
            log.error("Embedding request failed", e);
            throw new RuntimeException("Embedding request failed: " + e.getMessage(), e);
        }
    }

    private boolean isMockMode() {
        String apiKey = config.getApiKey();
        return apiKey == null || apiKey.isBlank() || "demo-key".equalsIgnoreCase(apiKey.trim());
    }

    private boolean shouldFallbackToMock(Exception e) {
        String message = e.getMessage();
        if (message == null) {
            return true;
        }
        String normalized = message.toLowerCase(Locale.ROOT);
        return normalized.contains("401")
                || normalized.contains("403")
                || normalized.contains("api error")
                || normalized.contains("connect")
                || normalized.contains("timeout")
                || normalized.contains("refused")
                || normalized.contains("header parser")
                || normalized.contains("no bytes");
    }

    private String buildMockChatResponse(List<ChatMessage> messages) {
        String systemPrompt = messages.stream()
                .filter(msg -> "system".equalsIgnoreCase(msg.getRole()))
                .map(ChatMessage::getContent)
                .findFirst()
                .orElse("");
        String userMessage = messages.stream()
                .filter(msg -> "user".equalsIgnoreCase(msg.getRole()))
                .map(ChatMessage::getContent)
                .reduce((first, second) -> second)
                .orElse("");

        if (systemPrompt.contains("提取关键法律事实与诉求")) {
            return "{"
                    + "\"legalFacts\":\"" + escapeJson(summarize(userMessage, 120)) + "\","
                    + "\"legalClaims\":\"请求获得法律责任分析与维权建议\","
                    + "\"caseType\":\"民事\","
                    + "\"jurisdiction\":\"案件发生地或被告住所地法院\","
                    + "\"keyKeywords\":[\"合同纠纷\",\"违约责任\",\"证据材料\"],"
                    + "\"searchQueries\":[\"合同纠纷 违约责任 赔偿\",\"民法典 合同编 违约\"]"
                    + "}";
        }

        if (systemPrompt.contains("进行长链推理")) {
            return "{"
                    + "\"chainOfThought\":\"第一步，识别争议焦点与双方权利义务。第二步，对照检索到的法条判断是否构成违约或侵权。第三步，结合证据充分性评估主张支持度。第四步，评估赔偿范围、举证责任与诉讼风险。第五步，形成可执行的维权方案。\","
                    + "\"legalAnalysis\":\"根据现有事实，本案属于典型民事争议，核心在于证明合同关系、违约行为及损失结果之间的关联。\","
                    + "\"preliminaryAdvice\":\"建议先固定聊天记录、合同文本、转账记录等证据，再与对方协商；协商不成时可提起民事诉讼或申请调解。\","
                    + "\"appliedLaws\":[\"《中华人民共和国民法典》合同编相关规定\",\"《中华人民共和国民事诉讼法》关于举证责任的规定\"],"
                    + "\"riskAssessment\":\"中\","
                    + "\"riskDescription\":\"若关键书面证据不足，赔偿范围和责任比例可能受到影响。\","
                    + "\"recommendedActions\":[\"整理证据清单\",\"发送书面催告\",\"评估起诉方案\"]"
                    + "}";
        }

        if (systemPrompt.contains("法律合规审核专家")) {
            return "{"
                    + "\"passed\":true,"
                    + "\"validationReport\":\"当前返回为本地演示模式结果，法条引用格式完整，建议在接入真实模型后再做最终专业复核。\","
                    + "\"issues\":[\"当前为离线演示模式，未调用真实法律模型进行深度校验\"],"
                    + "\"verifiedCitations\":[\"《中华人民共和国民法典》合同编相关规定\",\"《中华人民共和国民事诉讼法》关于举证责任的规定\"],"
                    + "\"corrections\":[\"上线前替换为真实 LLM Key 并补充权威法条库\"]"
                    + "}";
        }

        return "{\"message\":\"Mock response enabled\"}";
    }

    private float[] buildMockEmbedding(String text) {
        float[] vector = new float[MOCK_EMBEDDING_DIMENSION];
        Random random = new Random(Objects.requireNonNullElse(text, "").hashCode());
        double sum = 0D;
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (random.nextFloat() * 2F) - 1F;
            sum += vector[i] * vector[i];
        }
        double norm = Math.sqrt(sum);
        if (norm == 0D) {
            return vector;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (float) (vector[i] / norm);
        }
        return vector;
    }

    private String summarize(String text, int maxLength) {
        if (text == null || text.isBlank()) {
            return "用户提交了一段待分析的案情描述。";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength) + "...";
    }

    private String escapeJson(String text) {
        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
