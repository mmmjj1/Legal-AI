import React, { useEffect, useState, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { AnalysisResultResponse, AgentProgressMessage, AGENT_LABELS, AGENT_ICONS } from '../types';
import { getAnalysisResult } from '../api';

interface Props {
  analysisId: string;
  onComplete: (result: AnalysisResultResponse) => void;
  initialResult: AnalysisResultResponse;
}

const AGENTS = ['INTENT_DECOMPOSITION', 'RAG_RETRIEVAL', 'LEGAL_REASONING', 'COMPLIANCE_VERIFICATION'];

const AgentFlow: React.FC<Props> = ({ analysisId, onComplete, initialResult }) => {
  const [result, setResult] = useState<AnalysisResultResponse>(initialResult);
  const [currentAgent, setCurrentAgent] = useState<string | null>(null);
  const [summaries, setSummaries] = useState<Record<string, string>>({});
  const stompRef = useRef<Client | null>(null);
  const pollRef = useRef<ReturnType<typeof setInterval>>();

  useEffect(() => {
    if (result.status === 'COMPLETED' || result.status === 'FAILED') {
      return;
    }

    const socket = new SockJS('/ws/legal-analysis');
    const stompClient = new Client({
      webSocketFactory: () => socket,
      reconnectDelay: 5000,
      onConnect: () => {
        stompClient.subscribe(`/topic/analysis/${analysisId}`, (msg) => {
          const progress: AgentProgressMessage = JSON.parse(msg.body);
          setCurrentAgent(progress.agentType);
          setSummaries(prev => ({
            ...prev,
            [progress.agentType]: progress.summary,
          }));
        });
      },
    });

    stompClient.activate();
    stompRef.current = stompClient;

    pollRef.current = setInterval(async () => {
      try {
        const res = await getAnalysisResult(analysisId);
        setResult(res);
        if (res.status === 'COMPLETED' || res.status === 'FAILED') {
          onComplete(res);
          if (pollRef.current) clearInterval(pollRef.current);
          if (stompRef.current) stompRef.current.deactivate();
        }
      } catch {
        // retry on next poll
      }
    }, 2000);

    return () => {
      if (pollRef.current) clearInterval(pollRef.current);
      if (stompRef.current) stompRef.current.deactivate();
    };
  }, [analysisId, result.status]);

  const getStepStatus = (agentType: string) => {
    const step = result.steps?.find(s => s.agentType === agentType);
    if (!step) return 'PENDING';
    return step.status;
  };

  const agentIndex = AGENTS.indexOf(currentAgent || '');

  return (
    <div style={styles.container}>
      <div style={styles.header}>
        <h2 style={styles.title}>⚙️ 多智能体分析流程</h2>
        <div style={styles.progressBar}>
          <div style={{
            ...styles.progressFill,
            width: `${result.progress * 100}%`,
          }} />
        </div>
        <span style={styles.progressText}>
          {result.status === 'COMPLETED' ? '✅ 分析完成' :
           result.status === 'FAILED' ? '❌ 分析失败' :
           `进度 ${Math.round(result.progress * 100)}%`}
        </span>
      </div>

      <div style={styles.pipeline}>
        {AGENTS.map((agent, idx) => {
          const status = getStepStatus(agent);
          const isActive = agentIndex >= idx && result.status !== 'COMPLETED' && result.status !== 'FAILED';
          const isCurrent = currentAgent === agent;

          return (
            <React.Fragment key={agent}>
              <div style={{
                ...styles.agentNode,
                ...(status === 'COMPLETED' ? styles.agentCompleted : {}),
                ...(isCurrent ? styles.agentActive : {}),
                ...(status === 'FAILED' ? styles.agentFailed : {}),
                ...(status === 'PENDING' ? styles.agentPending : {}),
              }}>
                <div style={styles.agentIcon}>{AGENT_ICONS[agent]}</div>
                <div style={styles.agentLabel}>{AGENT_LABELS[agent]}</div>
                <div style={{
                  ...styles.statusBadge,
                  ...(status === 'COMPLETED' ? styles.statusCompleted :
                     status === 'RUNNING' ? styles.statusRunning :
                     status === 'FAILED' ? styles.statusFailed :
                     styles.statusPending),
                }}>
                  {status === 'COMPLETED' ? '✓' :
                   status === 'RUNNING' ? '⏳' :
                   status === 'FAILED' ? '✗' : '○'}
                </div>
                {summaries[agent] && (
                  <div style={styles.agentSummary}>{summaries[agent]}</div>
                )}
              </div>
              {idx < AGENTS.length - 1 && (
                <div style={{
                  ...styles.connector,
                  ...(getStepStatus(AGENTS[idx + 1]) !== 'PENDING' ? styles.connectorActive : {}),
                }}>
                  <span style={styles.connectorArrow}>→</span>
                </div>
              )}
            </React.Fragment>
          );
        })}
      </div>

      {result.status === 'FAILED' && result.errorMessage && (
        <div style={styles.errorBox}>
          <strong>分析失败：</strong>{result.errorMessage}
        </div>
      )}
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  container: {
    background: 'var(--card)',
    borderRadius: 'var(--radius)',
    boxShadow: 'var(--shadow)',
    padding: '24px',
    marginBottom: '24px',
  },
  header: {
    marginBottom: '24px',
  },
  title: {
    fontSize: '20px',
    fontWeight: 700,
    marginBottom: '12px',
  },
  progressBar: {
    height: '8px',
    background: '#e0e0e0',
    borderRadius: '4px',
    overflow: 'hidden',
    marginBottom: '8px',
  },
  progressFill: {
    height: '100%',
    background: 'linear-gradient(90deg, var(--primary), var(--primary-light))',
    borderRadius: '4px',
    transition: 'width 0.5s ease',
  },
  progressText: {
    fontSize: '13px',
    color: 'var(--text-secondary)',
    fontWeight: 500,
  },
  pipeline: {
    display: 'flex',
    alignItems: 'flex-start',
    justifyContent: 'center',
    flexWrap: 'wrap',
    gap: '0',
  },
  agentNode: {
    display: 'flex',
    flexDirection: 'column',
    alignItems: 'center',
    padding: '16px 20px',
    borderRadius: '12px',
    border: '2px solid var(--border)',
    minWidth: '160px',
    maxWidth: '200px',
    textAlign: 'center',
    transition: 'all 0.3s',
    position: 'relative',
  },
  agentCompleted: {
    borderColor: 'var(--success)',
    background: '#f1f8e9',
  },
  agentActive: {
    borderColor: 'var(--primary)',
    background: '#e8eaf6',
    boxShadow: '0 0 0 3px rgba(26,35,126,0.2)',
    animation: 'pulse 2s infinite',
  },
  agentFailed: {
    borderColor: 'var(--error)',
    background: '#ffebee',
  },
  agentPending: {
    opacity: 0.5,
  },
  agentIcon: {
    fontSize: '28px',
    marginBottom: '8px',
  },
  agentLabel: {
    fontSize: '13px',
    fontWeight: 600,
    marginBottom: '8px',
  },
  statusBadge: {
    width: '24px',
    height: '24px',
    borderRadius: '50%',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    fontSize: '12px',
    fontWeight: 700,
  },
  statusCompleted: {
    background: 'var(--success)',
    color: '#fff',
  },
  statusRunning: {
    background: 'var(--warning)',
    color: '#fff',
    animation: 'pulse 1s infinite',
  },
  statusFailed: {
    background: 'var(--error)',
    color: '#fff',
  },
  statusPending: {
    background: '#e0e0e0',
    color: '#999',
  },
  agentSummary: {
    fontSize: '11px',
    color: 'var(--text-secondary)',
    marginTop: '8px',
    maxWidth: '180px',
    wordBreak: 'break-word',
  },
  connector: {
    display: 'flex',
    alignItems: 'center',
    padding: '0 8px',
    marginTop: '32px',
  },
  connectorActive: {
    color: 'var(--success)',
  },
  connectorArrow: {
    fontSize: '20px',
    color: 'inherit',
  },
  errorBox: {
    marginTop: '16px',
    padding: '12px 16px',
    background: '#ffebee',
    color: 'var(--error)',
    borderRadius: '8px',
    fontSize: '14px',
  },
};

export default AgentFlow;
