package com.legalai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legalai.agent.*;
import com.legalai.dto.AnalysisResultResponse;
import com.legalai.dto.CaseInputRequest;
import com.legalai.model.AgentStep;
import com.legalai.model.CaseAnalysis;
import com.legalai.orchestrator.AgentOrchestrator;
import com.legalai.repository.AgentStepRepository;
import com.legalai.repository.CaseAnalysisRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AnalysisService {

    private final CaseAnalysisRepository caseAnalysisRepository;
    private final AgentStepRepository agentStepRepository;
    private final AgentOrchestrator orchestrator;
    private final ObjectMapper objectMapper;
    private final CacheService cacheService;

    public AnalysisService(CaseAnalysisRepository caseAnalysisRepository,
                           AgentStepRepository agentStepRepository,
                           AgentOrchestrator orchestrator,
                           ObjectMapper objectMapper,
                           @Autowired(required = false) CacheService cacheService) {
        this.caseAnalysisRepository = caseAnalysisRepository;
        this.agentStepRepository = agentStepRepository;
        this.orchestrator = orchestrator;
        this.objectMapper = objectMapper;
        this.cacheService = cacheService;
    }

    @Transactional
    public String submitAnalysis(CaseInputRequest request) {
        CaseAnalysis analysis = CaseAnalysis.builder()
                .title(request.getTitle())
                .rawInput(request.getCaseDescription())
                .status(CaseAnalysis.AnalysisStatus.PENDING)
                .totalSteps(4)
                .completedSteps(0)
                .createdAt(LocalDateTime.now())
                .build();

        analysis = caseAnalysisRepository.save(analysis);

        orchestrator.execute(
                analysis.getId(),
                request.getTitle(),
                request.getCaseDescription(),
                request.getCaseType(),
                request.getRelevantParties(),
                request.getAdditionalContext()
        );

        log.info("Analysis submitted: {}", analysis.getId());
        return analysis.getId();
    }

    public AnalysisResultResponse getResult(String analysisId) {
        if (cacheService != null) {
            Object cached = cacheService.getCachedAnalysisResult(analysisId);
            if (cached instanceof AnalysisResultResponse) {
                return (AnalysisResultResponse) cached;
            }
        }

        CaseAnalysis analysis = caseAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new RuntimeException("Analysis record not found: " + analysisId));

        AnalysisResultResponse response = buildResponse(analysis);

        if (analysis.getStatus() == CaseAnalysis.AnalysisStatus.COMPLETED && cacheService != null) {
            cacheService.cacheAnalysisResult(analysisId, response);
        }

        return response;
    }

    public List<AnalysisResultResponse> listAnalyses() {
        return caseAnalysisRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::buildResponse)
                .collect(Collectors.toList());
    }

    private AnalysisResultResponse buildResponse(CaseAnalysis a) {
        AnalysisResultResponse.AnalysisResultResponseBuilder builder = AnalysisResultResponse.builder()
                .analysisId(a.getId())
                .title(a.getTitle())
                .status(a.getStatus().name())
                .progress(a.getProgress())
                .errorMessage(a.getErrorMessage())
                .createdAt(a.getCreatedAt())
                .completedAt(a.getCompletedAt());

        try {
            if (a.getIntentResult() != null) {
                IntentResult ir = objectMapper.readValue(a.getIntentResult(), IntentResult.class);
                builder.intentResult(AnalysisResultResponse.IntentResult.builder()
                        .legalFacts(ir.getLegalFacts())
                        .legalClaims(ir.getLegalClaims())
                        .caseType(ir.getCaseType())
                        .jurisdiction(ir.getJurisdiction())
                        .keyKeywords(ir.getKeyKeywords())
                        .build());
            }

            if (a.getRetrievedLaws() != null) {
                RAGResult rr = objectMapper.readValue(a.getRetrievedLaws(), RAGResult.class);
                builder.ragResult(AnalysisResultResponse.RagResult.builder()
                        .documents(rr.getDocuments() != null ? rr.getDocuments().stream()
                                .map(d -> AnalysisResultResponse.RetrievedDocument.builder()
                                        .title(d.getTitle())
                                        .category(d.getCategory())
                                        .content(truncate(d.getContent(), 500))
                                        .similarity(d.getSimilarity())
                                        .build())
                                .collect(Collectors.toList()) : List.of())
                        .totalFound(rr.getTotalFound())
                        .build());
            }

            if (a.getReasoningResult() != null) {
                ReasoningResult rr = objectMapper.readValue(a.getReasoningResult(), ReasoningResult.class);
                builder.reasoningResult(AnalysisResultResponse.ReasoningResult.builder()
                        .chainOfThought(rr.getChainOfThought())
                        .legalAnalysis(rr.getLegalAnalysis())
                        .preliminaryAdvice(rr.getPreliminaryAdvice())
                        .appliedLaws(rr.getAppliedLaws())
                        .build());
            }

            if (a.getComplianceResult() != null) {
                ComplianceResult cr = objectMapper.readValue(a.getComplianceResult(), ComplianceResult.class);
                builder.complianceResult(AnalysisResultResponse.ComplianceResult.builder()
                        .passed(cr.isPassed())
                        .validationReport(cr.getValidationReport())
                        .issues(cr.getIssues())
                        .verifiedCitations(cr.getVerifiedCitations())
                        .build());
            }
        } catch (Exception e) {
            log.warn("Failed to parse analysis sub-results: {}", e.getMessage());
        }

        builder.finalAdvice(a.getFinalAdvice());

        List<AgentStep> steps = agentStepRepository.findByAnalysisIdOrderByStepOrderAsc(a.getId());
        builder.steps(steps.stream()
                .map(s -> AnalysisResultResponse.StepInfo.builder()
                        .agentType(s.getAgentType().name())
                        .stepOrder(s.getStepOrder())
                        .status(s.getStatus().name())
                        .durationMs(s.getDurationMs() != null ? s.getDurationMs() : 0)
                        .summary(truncate(s.getOutputData(), 200))
                        .build())
                .collect(Collectors.toList()));

        return builder.build();
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() > maxLen ? text.substring(0, maxLen) + "..." : text;
    }
}
