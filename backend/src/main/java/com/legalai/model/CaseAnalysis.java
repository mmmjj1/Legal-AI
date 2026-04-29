package com.legalai.model;

import javax.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;
import java.time.LocalDateTime;

@Entity
@Table(name = "case_analysis")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseAnalysis {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private String id;

    @Column(nullable = false, length = 1000)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawInput;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisStatus status;

    @Column(columnDefinition = "TEXT")
    private String intentResult;

    @Column(columnDefinition = "TEXT")
    private String retrievedLaws;

    @Column(columnDefinition = "TEXT")
    private String reasoningResult;

    @Column(columnDefinition = "TEXT")
    private String complianceResult;

    @Column(columnDefinition = "TEXT")
    private String finalAdvice;

    @Column(nullable = false)
    private Integer totalSteps;

    @Column(nullable = false)
    private Integer completedSteps;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime completedAt;

    public double getProgress() {
        if (totalSteps == null || totalSteps == 0) return 0.0;
        return (double) completedSteps / totalSteps;
    }

    public enum AnalysisStatus {
        PENDING, INTENT_ANALYZING, RAG_RETRIEVING, REASONING, COMPLIANCE_CHECKING, COMPLETED, FAILED
    }
}
