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
public class ComplianceResult {
    private boolean passed;
    private String validationReport;
    private List<String> issues;
    private List<String> verifiedCitations;
    private List<String> corrections;
}
