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
            log.error("LLM request failed", e);
            throw new RuntimeException("LLM request failed: " + e.getMessage(), e);
        }
    }

    public float[] getEmbedding(String text) {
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
            log.error("Embedding request failed", e);
            throw new RuntimeException("Embedding request failed: " + e.getMessage(), e);
        }
    }
}
