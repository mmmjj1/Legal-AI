import React, { useState, useCallback } from 'react';
import CaseInput from './components/CaseInput';
import AgentFlow from './components/AgentFlow';
import AnalysisResult from './components/AnalysisResult';
import HistoryList from './components/HistoryList';
import { AnalysisResultResponse } from './types';
import { submitAnalysis } from './api';

type Page = 'input' | 'analysis' | 'history';

const App: React.FC = () => {
  const [page, setPage] = useState<Page>('input');
  const [currentResult, setCurrentResult] = useState<AnalysisResultResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = useCallback(async (data: {
    title: string;
    caseDescription: string;
    caseType?: string;
    relevantParties?: string;
    additionalContext?: string;
  }) => {
    setLoading(true);
    setError(null);
    try {
      const res = await submitAnalysis({
        title: data.title,
        caseDescription: data.caseDescription,
        caseType: data.caseType || undefined,
        relevantParties: data.relevantParties || undefined,
        additionalContext: data.additionalContext || undefined,
      });
      setCurrentResult({
        analysisId: res.analysisId,
        title: data.title,
        status: 'PENDING',
        progress: 0,
        intentResult: null,
        ragResult: null,
        reasoningResult: null,
        complianceResult: null,
        finalAdvice: null,
        steps: [],
        errorMessage: null,
        createdAt: new Date().toISOString(),
        completedAt: null,
      });
      setPage('analysis');
    } catch (err: any) {
      setError(err.message || '提交失败，请稍后重试');
    } finally {
      setLoading(false);
    }
  }, []);

  const handleAnalysisComplete = useCallback((result: AnalysisResultResponse) => {
    setCurrentResult(result);
  }, []);

  const handleSelectHistory = useCallback((result: AnalysisResultResponse) => {
    setCurrentResult(result);
    if (result.status === 'COMPLETED' || result.status === 'FAILED') {
      setPage('analysis');
    } else {
      setPage('analysis');
    }
  }, []);

  return (
    <div style={styles.container}>
      <header style={styles.header}>
        <div style={styles.logo}>
          <span style={styles.logoIcon}>⚖️</span>
          <div>
            <h1 style={styles.title}>Legal AI 智能法律平台</h1>
            <p style={styles.subtitle}>多智能体协同 · 法律援助与案情分析</p>
          </div>
        </div>
        <nav style={styles.nav}>
          <button onClick={() => { setPage('input'); setError(null); }} style={{
            ...styles.navBtn,
            ...(page === 'input' ? styles.navBtnActive : {}),
          }}>
            新建分析
          </button>
          <button onClick={() => setPage('history')} style={{
            ...styles.navBtn,
            ...(page === 'history' ? styles.navBtnActive : {}),
          }}>
            历史记录
          </button>
          {currentResult && page === 'analysis' && (
            <button onClick={() => setPage('analysis')} style={{
              ...styles.navBtn,
              ...(page === 'analysis' ? styles.navBtnActive : {}),
            }}>
              当前分析
            </button>
          )}
        </nav>
      </header>

      <main style={styles.main}>
        {page === 'input' && (
          <CaseInput onSubmit={handleSubmit} loading={loading} error={error} />
        )}
        {page === 'analysis' && currentResult && (
          <div>
            <AgentFlow
              analysisId={currentResult.analysisId}
              onComplete={handleAnalysisComplete}
              initialResult={currentResult}
            />
            {currentResult.finalAdvice && (
              <AnalysisResult result={currentResult} />
            )}
          </div>
        )}
        {page === 'history' && (
          <HistoryList onSelect={handleSelectHistory} />
        )}
      </main>

      <footer style={styles.footer}>
        <p>Legal AI Platform · 基于多智能体协同架构 · AI建议仅供参考，不构成法律意见</p>
      </footer>
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  container: {
    minHeight: '100vh',
    display: 'flex',
    flexDirection: 'column',
  },
  header: {
    background: 'linear-gradient(135deg, var(--primary), var(--primary-light))',
    color: '#fff',
    padding: '16px 32px',
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: '12px',
    boxShadow: '0 2px 12px rgba(26,35,126,0.3)',
  },
  logo: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
  },
  logoIcon: {
    fontSize: '36px',
  },
  title: {
    fontSize: '22px',
    fontWeight: 700,
    margin: 0,
  },
  subtitle: {
    fontSize: '12px',
    opacity: 0.8,
    margin: 0,
  },
  nav: {
    display: 'flex',
    gap: '8px',
  },
  navBtn: {
    padding: '8px 16px',
    borderRadius: '8px',
    border: '1px solid rgba(255,255,255,0.3)',
    background: 'transparent',
    color: '#fff',
    cursor: 'pointer',
    fontSize: '14px',
    fontWeight: 500,
    transition: 'all 0.2s',
  },
  navBtnActive: {
    background: 'rgba(255,255,255,0.2)',
    borderColor: '#fff',
  },
  main: {
    flex: 1,
    maxWidth: '1200px',
    margin: '0 auto',
    padding: '24px 16px',
    width: '100%',
  },
  footer: {
    textAlign: 'center',
    padding: '16px',
    fontSize: '12px',
    color: 'var(--text-secondary)',
    borderTop: '1px solid var(--border)',
  },
};

export default App;
