import React from 'react';
import { AnalysisResultResponse, AGENT_LABELS } from '../types';

interface Props {
  result: AnalysisResultResponse;
}

const AnalysisResult: React.FC<Props> = ({ result }) => {
  if (!result.finalAdvice && !result.reasoningResult) {
    return (
      <div style={styles.container}>
        <div style={styles.waiting}>
          <div style={styles.spinner} />
          <p>分析尚未完成，请等待智能体处理...</p>
        </div>
      </div>
    );
  }

  return (
    <div style={styles.container}>
      <div style={styles.header}>
        <h2 style={styles.title}>📋 法律分析报告</h2>
        <span style={styles.badge}>
          {result.status === 'COMPLETED' ? '✅ 分析完成' : '⏳ 分析中'}
        </span>
      </div>

      {result.intentResult && (
        <Section title="🔍 意图拆解结果" defaultOpen>
          <InfoRow label="案件类型" value={result.intentResult.caseType} />
          <InfoRow label="管辖范围" value={result.intentResult.jurisdiction || '待判定'} />
          <InfoBlock label="法律事实" value={result.intentResult.legalFacts} />
          <InfoBlock label="法律诉求" value={result.intentResult.legalClaims} />
          {result.intentResult.keyKeywords?.length > 0 && (
            <div style={styles.tags}>
              {result.intentResult.keyKeywords.map((kw, i) => (
                <span key={i} style={styles.tag}>{kw}</span>
              ))}
            </div>
          )}
        </Section>
      )}

      {result.ragResult && (
        <Section title={`📚 RAG 检索结果（匹配 ${result.ragResult.totalFound} 条）`}>
          {result.ragResult.documents?.map((doc, i) => (
            <div key={i} style={styles.docCard}>
              <div style={styles.docHeader}>
                <strong>{doc.title}</strong>
                <span style={styles.docBadge}>{doc.category}</span>
                <span style={styles.similarity}>相似度: {(doc.similarity * 100).toFixed(0)}%</span>
              </div>
              <p style={styles.docContent}>{doc.content}</p>
            </div>
          ))}
          {(!result.ragResult.documents || result.ragResult.documents.length === 0) && (
            <p style={styles.emptyText}>未匹配到相关法律法规</p>
          )}
        </Section>
      )}

      {result.reasoningResult && (
        <Section title="⚖️ 法理推理分析" defaultOpen>
          <InfoBlock label="链式推理过程 (CoT)" value={result.reasoningResult.chainOfThought} />
          <InfoBlock label="法律分析结论" value={result.reasoningResult.legalAnalysis} />
          <InfoBlock label="初步法律建议" value={result.reasoningResult.preliminaryAdvice} />
          {result.reasoningResult.appliedLaws?.length > 0 && (
            <div style={styles.lawList}>
              <strong>适用法律法规：</strong>
              <ul>
                {result.reasoningResult.appliedLaws.map((law, i) => (
                  <li key={i}>{law}</li>
                ))}
              </ul>
            </div>
          )}
        </Section>
      )}

      {result.complianceResult && (
        <Section title={`✅ 合规校验（${result.complianceResult.passed ? '通过' : '存在问题'}）`}>
          <InfoBlock label="校验报告" value={result.complianceResult.validationReport} />
          {result.complianceResult.issues?.length > 0 && (
            <div style={styles.issueList}>
              <strong style={{ color: 'var(--error)' }}>发现的问题：</strong>
              <ul>
                {result.complianceResult.issues.map((issue, i) => (
                  <li key={i} style={{ color: 'var(--error)' }}>{issue}</li>
                ))}
              </ul>
            </div>
          )}
          {result.complianceResult.verifiedCitations?.length > 0 && (
            <div>
              <strong style={{ color: 'var(--success)' }}>已核实的引用：</strong>
              <ul>
                {result.complianceResult.verifiedCitations.map((c, i) => (
                  <li key={i} style={{ color: 'var(--success)' }}>{c}</li>
                ))}
              </ul>
            </div>
          )}
        </Section>
      )}

      {result.finalAdvice && (
        <Section title="📝 最终法律建议书" defaultOpen>
          <pre style={styles.advice} dangerouslySetInnerHTML={{ __html: formatAdvice(result.finalAdvice) }} />
        </Section>
      )}

      {result.steps?.length > 0 && (
        <Section title="⏱️ 执行步骤详情">
          <table style={styles.table}>
            <thead>
              <tr>
                <th style={styles.th}>步骤</th>
                <th style={styles.th}>智能体</th>
                <th style={styles.th}>状态</th>
                <th style={styles.th}>耗时</th>
                <th style={styles.th}>摘要</th>
              </tr>
            </thead>
            <tbody>
              {result.steps.map((step, i) => (
                <tr key={i} style={styles.tr}>
                  <td style={styles.td}>{step.stepOrder}</td>
                  <td style={styles.td}>{AGENT_LABELS[step.agentType] || step.agentType}</td>
                  <td style={styles.td}>
                    <span style={{
                      ...styles.statusBadge,
                      background: step.status === 'COMPLETED' ? '#e8f5e9' :
                                  step.status === 'FAILED' ? '#ffebee' :
                                  step.status === 'RUNNING' ? '#fff3e0' : '#f5f5f5',
                      color: step.status === 'COMPLETED' ? 'var(--success)' :
                             step.status === 'FAILED' ? 'var(--error)' :
                             step.status === 'RUNNING' ? 'var(--warning)' : '#999',
                    }}>
                      {step.status}
                    </span>
                  </td>
                  <td style={styles.td}>{step.durationMs > 0 ? `${(step.durationMs / 1000).toFixed(1)}s` : '-'}</td>
                  <td style={{...styles.td, maxWidth: '300px'}}>{step.summary || '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Section>
      )}

      {result.errorMessage && (
        <div style={styles.errorBox}>
          <strong>❌ 错误信息：</strong>{result.errorMessage}
        </div>
      )}
    </div>
  );
};

const Section: React.FC<{
  title: string;
  children: React.ReactNode;
  defaultOpen?: boolean;
}> = ({ title, children, defaultOpen }) => {
  const [open, setOpen] = React.useState(defaultOpen ?? false);
  return (
    <div style={styles.section}>
      <button onClick={() => setOpen(!open)} style={styles.sectionHeader}>
        <span>{title}</span>
        <span>{open ? '▲' : '▼'}</span>
      </button>
      {open && <div style={styles.sectionBody}>{children}</div>}
    </div>
  );
};

const InfoRow: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div style={styles.infoRow}>
    <span style={styles.infoLabel}>{label}:</span>
    <span style={styles.infoValue}>{value || '-'}</span>
  </div>
);

const InfoBlock: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div style={styles.infoBlock}>
    <strong style={styles.infoLabel}>{label}:</strong>
    <p style={styles.blockText}>{value || '-'}</p>
  </div>
);

function formatAdvice(text: string): string {
  return text
    .replace(/【(.+?)】/g, '<strong style="color:var(--primary)">【$1】</strong>')
    .replace(/\n/g, '<br/>');
}

const styles: Record<string, React.CSSProperties> = {
  container: {
    background: 'var(--card)',
    borderRadius: 'var(--radius)',
    boxShadow: 'var(--shadow)',
    overflow: 'hidden',
  },
  header: {
    padding: '20px 24px',
    borderBottom: '1px solid var(--border)',
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  title: {
    fontSize: '20px',
    fontWeight: 700,
  },
  badge: {
    padding: '4px 12px',
    borderRadius: '20px',
    fontSize: '13px',
    fontWeight: 600,
    background: '#e8eaf6',
    color: 'var(--primary)',
  },
  waiting: {
    padding: '60px 24px',
    textAlign: 'center',
    color: 'var(--text-secondary)',
  },
  spinner: {
    width: '40px',
    height: '40px',
    margin: '0 auto 16px',
    border: '3px solid var(--border)',
    borderTopColor: 'var(--primary)',
    borderRadius: '50%',
    animation: 'spin 1s linear infinite',
  },
  section: {
    borderBottom: '1px solid var(--border)',
  },
  sectionHeader: {
    width: '100%',
    padding: '14px 24px',
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    border: 'none',
    background: '#fafafa',
    cursor: 'pointer',
    fontSize: '15px',
    fontWeight: 600,
    textAlign: 'left',
  },
  sectionBody: {
    padding: '20px 24px',
  },
  infoRow: {
    marginBottom: '8px',
    fontSize: '14px',
  },
  infoLabel: {
    fontWeight: 600,
    marginRight: '8px',
  },
  infoValue: {
    color: 'var(--text-secondary)',
  },
  infoBlock: {
    marginBottom: '12px',
  },
  blockText: {
    marginTop: '4px',
    lineHeight: '1.8',
    color: 'var(--text)',
    whiteSpace: 'pre-wrap',
    wordBreak: 'break-word',
  },
  tags: {
    display: 'flex',
    flexWrap: 'wrap',
    gap: '6px',
    marginTop: '8px',
  },
  tag: {
    padding: '3px 10px',
    borderRadius: '16px',
    fontSize: '12px',
    background: '#e8eaf6',
    color: 'var(--primary)',
    fontWeight: 500,
  },
  docCard: {
    padding: '12px',
    marginBottom: '10px',
    borderRadius: '8px',
    background: '#fafafa',
    border: '1px solid var(--border)',
  },
  docHeader: {
    display: 'flex',
    alignItems: 'center',
    gap: '10px',
    marginBottom: '6px',
    flexWrap: 'wrap',
  },
  docBadge: {
    padding: '2px 8px',
    borderRadius: '4px',
    fontSize: '11px',
    background: '#e0e0e0',
    color: 'var(--text-secondary)',
  },
  similarity: {
    fontSize: '12px',
    color: 'var(--primary)',
    fontWeight: 600,
  },
  docContent: {
    fontSize: '13px',
    color: 'var(--text-secondary)',
    lineHeight: '1.6',
  },
  lawList: {
    marginTop: '8px',
    paddingLeft: '20px',
    fontSize: '14px',
    lineHeight: '2',
  },
  issueList: {
    marginTop: '8px',
    paddingLeft: '20px',
    fontSize: '14px',
    lineHeight: '2',
  },
  emptyText: {
    color: 'var(--text-secondary)',
    fontStyle: 'italic',
  },
  advice: {
    whiteSpace: 'pre-wrap',
    fontFamily: 'inherit',
    fontSize: '14px',
    lineHeight: '1.8',
    background: '#fafafa',
    padding: '20px',
    borderRadius: '8px',
    border: '1px solid var(--border)',
  },
  table: {
    width: '100%',
    borderCollapse: 'collapse',
    fontSize: '13px',
  },
  th: {
    textAlign: 'left',
    padding: '10px 12px',
    borderBottom: '2px solid var(--border)',
    fontWeight: 600,
  },
  td: {
    padding: '8px 12px',
    borderBottom: '1px solid var(--border)',
    color: 'var(--text-secondary)',
  },
  tr: {
    borderBottom: '1px solid var(--border)',
  },
  statusBadge: {
    padding: '2px 8px',
    borderRadius: '4px',
    fontSize: '12px',
    fontWeight: 600,
  },
  errorBox: {
    padding: '16px 24px',
    background: '#ffebee',
    color: 'var(--error)',
    fontSize: '14px',
  },
};

export default AnalysisResult;
