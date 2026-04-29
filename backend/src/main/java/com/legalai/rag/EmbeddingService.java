package com.legalai.rag;

import com.legalai.llm.LLMClient;
import com.legalai.service.CacheService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Slf4j
@Service
public class EmbeddingService {

    private final LLMClient llmClient;
    private final CacheService cacheService;

    public EmbeddingService(LLMClient llmClient,
                            @Autowired(required = false) CacheService cacheService) {
        this.llmClient = llmClient;
        this.cacheService = cacheService;
    }

    public float[] embed(String text) {
        String hash = sha256(text);
        if (cacheService != null) {
            float[] cached = cacheService.getCachedEmbedding(hash);
            if (cached != null) {
                log.debug("Using cached embedding for hash: {}", hash);
                return cached;
            }
        }

        log.debug("Generating new embedding for text (length={})", text.length());
        float[] embedding = llmClient.getEmbedding(text);
        if (embedding != null && cacheService != null) {
            cacheService.cacheEmbedding(hash, embedding);
        }
        return embedding;
    }

    public float[] embedBatch(String... texts) {
        if (texts == null || texts.length == 0) return new float[0];
        String combined = String.join(" ", texts);
        return embed(combined);
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }
}
