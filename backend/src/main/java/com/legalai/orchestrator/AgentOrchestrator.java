package com.legalai.orchestrator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legalai.agent.*;
import com.legalai.config.AgentConfigProperties;
import com.legalai.dto.AgentProgressMessage;
import com.legalai.model.AgentStep;
import com.legalai.model.CaseAnalysis;
import com.legalai.repository.AgentStepRepository;
import com.legalai.repository.CaseAnalysisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentOrchestrator {

    private final IntentDecompositionAgent intentAgent;
    private final RAGRetrievalAgent ragAgent;
    private final LegalReasoningAgent reasoningAgent;
    private final ComplianceVerificationAgent complianceAgent;
    private final CaseAnalysisRepository caseAnalysisRepository;
    private final AgentStepRepository agentStepRepository;
    private final AgentConfigProperties agentConfig;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    private static final int TOTAL_STEPS = 4;

    @Async
    public void execute(String analysisId, String title, String caseDescription,
                        String caseType, String parties, String context) {
        CaseAnalysis analysis = caseAnalysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            log.error("Analysis not found: {}", analysisId);
            return;
        }

        try {
            executeStep1(analysis, caseDescription, caseType, parties, context);
            if (analysis.getStatus() == CaseAnalysis.AnalysisStatus.FAILED) return;

            executeStep2(analysis);
            if (analysis.getStatus() == CaseAnalysis.AnalysisStatus.FAILED) return;

            executeStep3(analysis);
            if (analysis.getStatus() == CaseAnalysis.AnalysisStatus.FAILED) return;

            executeStep4(analysis);

            analysis.setStatus(CaseAnalysis.AnalysisStatus.COMPLETED);
            analysis.setCompletedSteps(TOTAL_STEPS);
            analysis.setCompletedAt(LocalDateTime.now());
            caseAnalysisRepository.save(analysis);

            sendProgress(analysisId, "COMPLETED", TOTAL_STEPS, TOTAL_STEPS, "全部分析步骤已完成");
            log.info("[Orchestrator] Analysis pipeline completed for: {}", analysisId);

        } catch (Exception e) {
            log.error("[Orchestrator] Pipeline failed for: {}", analysisId, e);
            analysis.setStatus(CaseAnalysis.AnalysisStatus.FAILED);
            analysis.setErrorMessage(e.getMessage());
            caseAnalysisRepository.save(analysis);
            sendProgress(analysisId, "FAILED", analysis.getCompletedSteps(), TOTAL_STEPS, "分析失败: " + e.getMessage());
        }
    }

    private void executeStep1(CaseAnalysis analysis, String caseDescription,
                              String caseType, String parties, String context) throws JsonProcessingException {
        log.info("[Orchestrator] Step 1: Intent Decomposition");
        updateStatus(analysis, CaseAnalysis.AnalysisStatus.INTENT_ANALYZING);

        AgentStep step = createStep(analysis, AgentStep.AgentType.INTENT_DECOMPOSITION, 1);
        sendProgress(analysis.getId(), "INTENT_DECOMPOSITION", 0, TOTAL_STEPS, "正在拆解案情意图与提取法律事实...");

        IntentResult intentResult = intentAgent.analyze(caseDescription, caseType, parties, context);

        analysis.setIntentResult(objectMapper.writeValueAsString(intentResult));
        analysis.setStatus(CaseAnalysis.AnalysisStatus.INTENT_ANALYZING);
        completeStep(step, objectMapper.writeValueAsString(intentResult));

        sendProgress(analysis.getId(), "INTENT_DECOMPOSITION", 1, TOTAL_STEPS,
                "意图拆解完成，案件类型: " + intentResult.getCaseType());
    }

    private void executeStep2(CaseAnalysis analysis) throws JsonProcessingException {
        log.info("[Orchestrator] Step 2: RAG Retrieval");
        updateStatus(analysis, CaseAnalysis.AnalysisStatus.RAG_RETRIEVING);

        IntentResult intentResult = objectMapper.readValue(analysis.getIntentResult(), IntentResult.class);

        AgentStep step = createStep(analysis, AgentStep.AgentType.RAG_RETRIEVAL, 2);
        sendProgress(analysis.getId(), "RAG_RETRIEVAL", 1, TOTAL_STEPS, "正在检索相关法律法规与指导案例...");

        RAGResult ragResult = ragAgent.retrieve(intentResult);

        analysis.setRetrievedLaws(objectMapper.writeValueAsString(ragResult));
        completeStep(step, "检索到 " + ragResult.getTotalFound() + " 条相关法律知识");

        sendProgress(analysis.getId(), "RAG_RETRIEVAL", 2, TOTAL_STEPS,
                "知识检索完成，匹配到 " + ragResult.getTotalFound() + " 条记录");
    }

    private void executeStep3(CaseAnalysis analysis) throws JsonProcessingException {
        log.info("[Orchestrator] Step 3: Legal Reasoning (CoT)");
        updateStatus(analysis, CaseAnalysis.AnalysisStatus.REASONING);

        IntentResult intentResult = objectMapper.readValue(analysis.getIntentResult(), IntentResult.class);
        RAGResult ragResult = objectMapper.readValue(analysis.getRetrievedLaws(), RAGResult.class);

        AgentStep step = createStep(analysis, AgentStep.AgentType.LEGAL_REASONING, 3);
        sendProgress(analysis.getId(), "LEGAL_REASONING", 2, TOTAL_STEPS, "正在进行法理长链推理分析...");

        ReasoningResult reasoningResult = reasoningAgent.reason(intentResult, ragResult);

        analysis.setReasoningResult(objectMapper.writeValueAsString(reasoningResult));
        completeStep(step, objectMapper.writeValueAsString(reasoningResult));

        sendProgress(analysis.getId(), "LEGAL_REASONING", 3, TOTAL_STEPS,
                "法理推理完成，风险等级: " + reasoningResult.getRiskAssessment());
    }

    private void executeStep4(CaseAnalysis analysis) throws JsonProcessingException {
        log.info("[Orchestrator] Step 4: Compliance Verification");
        updateStatus(analysis, CaseAnalysis.AnalysisStatus.COMPLIANCE_CHECKING);

        ReasoningResult reasoningResult = objectMapper.readValue(analysis.getReasoningResult(), ReasoningResult.class);
        RAGResult ragResult = objectMapper.readValue(analysis.getRetrievedLaws(), RAGResult.class);

        AgentStep step = createStep(analysis, AgentStep.AgentType.COMPLIANCE_VERIFICATION, 4);
        sendProgress(analysis.getId(), "COMPLIANCE_VERIFICATION", 3, TOTAL_STEPS, "正在进行合规交叉验证闭环...");

        ComplianceResult complianceResult = complianceAgent.verify(reasoningResult, ragResult);

        analysis.setComplianceResult(objectMapper.writeValueAsString(complianceResult));
        buildFinalAdvice(analysis, reasoningResult, complianceResult);
        completeStep(step, objectMapper.writeValueAsString(complianceResult));

        sendProgress(analysis.getId(), "COMPLIANCE_VERIFICATION", 4, TOTAL_STEPS,
                "合规校验完成，校验" + (complianceResult.isPassed() ? "通过" : "发现" + complianceResult.getIssues().size() + "个问题"));
    }

    private void buildFinalAdvice(CaseAnalysis analysis, ReasoningResult reasoning, ComplianceResult compliance) {
        StringBuilder advice = new StringBuilder();
        advice.append("========================================\n");
        advice.append("        法律分析建议书\n");
        advice.append("========================================\n\n");

        advice.append("【法律分析结论】\n");
        advice.append(reasoning.getLegalAnalysis()).append("\n\n");

        advice.append("【适用法律法规】\n");
        for (String law : reasoning.getAppliedLaws()) {
            advice.append("  - ").append(law).append("\n");
        }
        advice.append("\n");

        advice.append("【初步法律建议】\n");
        advice.append(reasoning.getPreliminaryAdvice()).append("\n\n");

        advice.append("【风险评估】").append(reasoning.getRiskAssessment()).append("\n");
        advice.append(reasoning.getRiskDescription()).append("\n\n");

        advice.append("【建议行动】\n");
        int idx = 1;
        for (String action : reasoning.getRecommendedActions()) {
            advice.append("  ").append(idx++).append(". ").append(action).append("\n");
        }
        advice.append("\n");

        advice.append("【合规校验】\n");
        advice.append("校验状态: ").append(compliance.isPassed() ? "通过" : "存在问题").append("\n");
        advice.append(compliance.getValidationReport()).append("\n\n");

        if (compliance.getCorrections() != null && !compliance.getCorrections().isEmpty()) {
            advice.append("【修正建议】\n");
            for (String correction : compliance.getCorrections()) {
                advice.append("  - ").append(correction).append("\n");
            }
            advice.append("\n");
        }

        advice.append("========================================\n");
        advice.append("免责声明: 本建议由AI生成，仅供参考，不构成法律意见。建议咨询专业律师。\n");
        advice.append("========================================\n");

        analysis.setFinalAdvice(advice.toString());
    }

    private AgentStep createStep(CaseAnalysis analysis, AgentStep.AgentType agentType, int order) {
        AgentStep step = AgentStep.builder()
                .analysis(analysis)
                .agentType(agentType)
                .stepOrder(order)
                .status(AgentStep.StepStatus.RUNNING)
                .retryCount(0)
                .startedAt(LocalDateTime.now())
                .build();
        return agentStepRepository.save(step);
    }

    private void completeStep(AgentStep step, String output) {
        step.setStatus(AgentStep.StepStatus.COMPLETED);
        step.setOutputData(output);
        step.setDurationMs(Duration.between(step.getStartedAt(), LocalDateTime.now()).toMillis());
        step.setCompletedAt(LocalDateTime.now());
        agentStepRepository.save(step);

        CaseAnalysis analysis = step.getAnalysis();
        analysis.setCompletedSteps(analysis.getCompletedSteps() + 1);
        caseAnalysisRepository.save(analysis);
    }

    private void updateStatus(CaseAnalysis analysis, CaseAnalysis.AnalysisStatus status) {
        analysis.setStatus(status);
        caseAnalysisRepository.save(analysis);
    }

    private void sendProgress(String analysisId, String agentType, int currentStep,
                              int totalSteps, String summary) {
        AgentProgressMessage message = AgentProgressMessage.builder()
                .analysisId(analysisId)
                .agentType(agentType)
                .status("RUNNING")
                .currentStep(currentStep)
                .totalSteps(totalSteps)
                .progress((double) currentStep / totalSteps)
                .summary(summary)
                .timestamp(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSend("/topic/analysis/" + analysisId, message);
    }
}
