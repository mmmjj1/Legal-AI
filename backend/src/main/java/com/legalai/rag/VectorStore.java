package com.legalai.rag;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class VectorStore {

    private final Map<String, VectorDocument> documents = new ConcurrentHashMap<>();

    public void addDocument(VectorDocument doc) {
        documents.put(doc.getId(), doc);
    }

    public void addDocuments(List<VectorDocument> docs) {
        docs.forEach(this::addDocument);
    }

    public VectorDocument getDocument(String id) {
        return documents.get(id);
    }

    public void removeDocument(String id) {
        documents.remove(id);
    }

    public int size() {
        return documents.size();
    }

    public void clear() {
        documents.clear();
    }

    public List<Map.Entry<VectorDocument, Double>> search(float[] queryEmbedding, int topK, double threshold) {
        List<ScoredDocument> scores = new ArrayList<>();

        for (VectorDocument doc : documents.values()) {
            if (doc.getEmbedding() == null) continue;
            double similarity = cosineSimilarity(queryEmbedding, doc.getEmbedding());
            if (similarity >= threshold) {
                scores.add(new ScoredDocument(doc, similarity));
            }
        }

        scores.sort((a, b) -> Double.compare(b.score, a.score));

        List<Map.Entry<VectorDocument, Double>> results = new ArrayList<>();
        for (int i = 0; i < Math.min(topK, scores.size()); i++) {
            ScoredDocument sd = scores.get(i);
            results.add(new AbstractMap.SimpleEntry<>(sd.document, sd.score));
        }

        log.debug("Vector search found {} results (topK={}, threshold={})", results.size(), topK, threshold);
        return results;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) return 0.0;
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private static class ScoredDocument {
        final VectorDocument document;
        final double score;
        ScoredDocument(VectorDocument document, double score) {
            this.document = document;
            this.score = score;
        }
    }
}
