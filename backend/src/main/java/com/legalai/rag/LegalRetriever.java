package com.legalai.rag;

import com.legalai.config.RAGConfigProperties;
import com.legalai.model.LegalKnowledge;
import com.legalai.repository.LegalKnowledgeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LegalRetriever {

    private final VectorStore vectorStore;
    private final EmbeddingService embeddingService;
    private final RAGConfigProperties ragConfig;
    private final LegalKnowledgeRepository legalKnowledgeRepository;

    public List<RetrievalResult> retrieve(List<String> queries, List<String> categories) {
        List<RetrievalResult> allResults = new ArrayList<>();

        float[] queryEmbedding = embeddingService.embedBatch(queries.toArray(new String[0]));

        if (queryEmbedding != null && vectorStore.size() > 0) {
            List<Map.Entry<VectorDocument, Double>> vectorResults = vectorStore.search(
                    queryEmbedding,
                    ragConfig.getTopK(),
                    ragConfig.getSimilarityThreshold()
            );

            for (Map.Entry<VectorDocument, Double> entry : vectorResults) {
                allResults.add(RetrievalResult.builder()
                        .title(entry.getKey().getTitle())
                        .content(entry.getKey().getContent())
                        .category(entry.getKey().getCategory())
                        .type(entry.getKey().getType())
                        .similarity(entry.getValue())
                        .source("vector")
                        .build());
            }
        }

        List<LegalKnowledge> keywordResults = new ArrayList<>();
        for (String query : queries) {
            keywordResults.addAll(legalKnowledgeRepository.searchByKeyword(query));
        }

        if (categories != null && !categories.isEmpty()) {
            keywordResults.addAll(legalKnowledgeRepository.findByCategoryIn(categories));
        }

        for (LegalKnowledge lk : keywordResults.stream().distinct().collect(Collectors.toList())) {
            boolean alreadyAdded = allResults.stream()
                    .anyMatch(r -> r.getTitle().equals(lk.getTitle()));
            if (!alreadyAdded) {
                allResults.add(RetrievalResult.builder()
                        .title(lk.getTitle())
                        .content(lk.getContent())
                        .category(lk.getCategory())
                        .type(lk.getType().name())
                        .similarity(0.75)
                        .source("keyword")
                        .build());
            }
        }

        allResults.sort((a, b) -> Double.compare(b.getSimilarity(), a.getSimilarity()));

        List<RetrievalResult> topResults = allResults.stream()
                .limit(ragConfig.getTopK() * 2)
                .collect(Collectors.toList());

        log.info("RAG retrieved {} total results, returning top {}", allResults.size(), topResults.size());
        return topResults;
    }

    public String formatRetrievedKnowledge(List<RetrievalResult> results) {
        if (results == null || results.isEmpty()) {
            return "No directly relevant laws or regulations found.";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < results.size(); i++) {
            RetrievalResult r = results.get(i);
            sb.append("[").append(i + 1).append("] ");
            sb.append(r.getTitle()).append(" (").append(r.getCategory()).append(")\n");
            sb.append(r.getContent()).append("\n");
            sb.append("Similarity: ").append(String.format("%.2f", r.getSimilarity())).append("\n\n");
        }
        return sb.toString();
    }
}
