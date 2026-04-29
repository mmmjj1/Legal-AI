package com.legalai.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntentResult {
    private String legalFacts;
    private String legalClaims;
    private String caseType;
    private String jurisdiction;
    private List<String> keyKeywords;
    private List<String> searchQueries;
}
