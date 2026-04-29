package com.legalai.agent;

import com.legalai.rag.RetrievalResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RAGResult {
    private List<RetrievalResult> documents;
    private String formattedKnowledge;
    private int totalFound;
}
