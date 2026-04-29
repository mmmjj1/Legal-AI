package com.legalai.agent;

import com.legalai.rag.LegalRetriever;
import com.legalai.rag.RetrievalResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RAGRetrievalAgent {

    private final LegalRetriever legalRetriever;

    public RAGResult retrieve(IntentResult intentResult) {
        log.info("[RAGRetrieval] Retrieving relevant legal knowledge...");

        List<RetrievalResult> retrievalResults = legalRetriever.retrieve(
                intentResult.getSearchQueries(),
                List.of(intentResult.getCaseType())
        );

        String formattedKnowledge = legalRetriever.formatRetrievedKnowledge(retrievalResults);

        log.info("[RAGRetrieval] Found {} relevant documents", retrievalResults.size());

        return RAGResult.builder()
                .documents(retrievalResults)
                .formattedKnowledge(formattedKnowledge)
                .totalFound(retrievalResults.size())
                .build();
    }
}
