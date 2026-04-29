export interface CaseInputRequest {
  title: string;
  caseDescription: string;
  caseType?: string;
  relevantParties?: string;
  additionalContext?: string;
}

export interface IntentResult {
  legalFacts: string;
  legalClaims: string;
  caseType: string;
  jurisdiction: string;
  keyKeywords: string[];
}

export interface RetrievedDocument {
  title: string;
  category: string;
  content: string;
  similarity: number;
}

export interface RagResult {
  documents: RetrievedDocument[];
  totalFound: number;
}

export interface ReasoningResult {
  chainOfThought: string;
  legalAnalysis: string;
  preliminaryAdvice: string;
  appliedLaws: string[];
}

export interface ComplianceResult {
  passed: boolean;
  validationReport: string;
  issues: string[];
  verifiedCitations: string[];
}

export interface StepInfo {
  agentType: string;
  stepOrder: number;
  status: string;
  durationMs: number;
  summary: string;
}

export interface AnalysisResultResponse {
  analysisId: string;
  title: string;
  status: string;
  progress: number;
  intentResult: IntentResult | null;
  ragResult: RagResult | null;
  reasoningResult: ReasoningResult | null;
  complianceResult: ComplianceResult | null;
  finalAdvice: string | null;
  steps: StepInfo[];
  errorMessage: string | null;
  createdAt: string;
  completedAt: string | null;
}

export interface AgentProgressMessage {
  analysisId: string;
  agentType: string;
  status: string;
  currentStep: number;
  totalSteps: number;
  progress: number;
  summary: string;
  timestamp: string;
}

export const AGENT_LABELS: Record<string, string> = {
  'INTENT_DECOMPOSITION': '意图拆解 Agent',
  'RAG_RETRIEVAL': 'RAG 检索 Agent',
  'LEGAL_REASONING': '法理推理 Agent',
  'COMPLIANCE_VERIFICATION': '合规校验 Agent',
};

export const AGENT_ICONS: Record<string, string> = {
  'INTENT_DECOMPOSITION': '🔍',
  'RAG_RETRIEVAL': '📚',
  'LEGAL_REASONING': '⚖️',
  'COMPLIANCE_VERIFICATION': '✅',
};
