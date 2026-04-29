import React, { useEffect, useState } from 'react';
import { AnalysisResultResponse } from '../types';
import { listAnalyses } from '../api';

interface Props {
  onSelect: (result: AnalysisResultResponse) => void;
}

const STATUS_MAP: Record<string, { label: string; color: string; bg: string }> = {
  'PENDING': { label: '等待中', color: '#999', bg: '#f5f5f5' },
  'INTENT_ANALYZING': { label: '意图拆解中', color: '#1565c0', bg: '#e3f2fd' },
  'RAG_RETRIEVING': { label: '检索中', color: '#6a1b9a', bg: '#f3e5f5' },
  'REASONING': { label: '推理中', color: '#e65100', bg: '#fff3e0' },
  'COMPLIANCE_CHECKING': { label: '校验中', color: '#2e7d32', bg: '#e8f5e9' },
  'COMPLETED': { label: '已完成', color: '#2e7d32', bg: '#e8f5e9' },
  'FAILED': { label: '失败', color: '#c62828', bg: '#ffebee' },
};

const HistoryList: React.FC<Props> = ({ onSelect }) => {
  const [analyses, setAnalyses] = useState<AnalysisResultResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    loadAnalyses();
  }, []);

  const loadAnalyses = async () => {
    try {
      setLoading(true);
      const data = await listAnalyses();
      setAnalyses(data);
    } catch (err: any) {
      setError(err.message || '加载失败');
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div style={styles.container}>
        <div style={styles.emptyState}>
          <div style={styles.spinner} />
          <p>加载中...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div style={styles.container}>
        <div style={styles.emptyState}>
          <p style={{ color: 'var(--error)' }}>❌ {error}</p>
          <button onClick={loadAnalyses} style={styles.retryBtn}>重试</button>
        </div>
      </div>
    );
  }

  return (
    <div style={styles.container}>
      <div style={styles.header}>
        <h2 style={styles.title}>📋 历史分析记录</h2>
        <button onClick={loadAnalyses} style={styles.refreshBtn}>🔄 刷新</button>
      </div>

      {analyses.length === 0 ? (
        <div style={styles.emptyState}>
          <p style={{ fontSize: '48px', marginBottom: '12px' }}>📭</p>
          <p style={{ color: 'var(--text-secondary)' }}>暂无分析记录</p>
          <p style={{ fontSize: '13px', color: 'var(--text-secondary)', marginTop: '4px' }}>
            提交一个新的案件分析开始使用
          </p>
        </div>
      ) : (
        <div style={styles.list}>
          {analyses.map(a => {
            const statusInfo = STATUS_MAP[a.status] || STATUS_MAP['PENDING'];
            return (
              <div
                key={a.analysisId}
                onClick={() => onSelect(a)}
                style={styles.item}
              >
                <div style={styles.itemMain}>
                  <h3 style={styles.itemTitle}>{a.title}</h3>
                  <div style={styles.itemMeta}>
                    <span style={{
                      ...styles.statusTag,
                      background: statusInfo.bg,
                      color: statusInfo.color,
                    }}>
                      {statusInfo.label}
                    </span>
                    <span style={styles.dateText}>
                      {new Date(a.createdAt).toLocaleString('zh-CN')}
                    </span>
                  </div>
                </div>
                <div style={styles.itemProgress}>
                  <div style={styles.miniProgress}>
                    <div style={{
                      ...styles.miniProgressFill,
                      width: `${a.progress * 100}%`,
                    }} />
                  </div>
                  <span style={styles.progressPercent}>
                    {Math.round(a.progress * 100)}%
                  </span>
                </div>
                <span style={styles.arrow}>→</span>
              </div>
            );
          })}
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
  refreshBtn: {
    padding: '6px 14px',
    borderRadius: '6px',
    border: '1px solid var(--border)',
    background: '#fff',
    cursor: 'pointer',
    fontSize: '13px',
  },
  list: {
    display: 'flex',
    flexDirection: 'column',
  },
  item: {
    display: 'flex',
    alignItems: 'center',
    padding: '16px 24px',
    borderBottom: '1px solid var(--border)',
    cursor: 'pointer',
    transition: 'background 0.2s',
    gap: '16px',
  },
  itemMain: {
    flex: 1,
  },
  itemTitle: {
    fontSize: '15px',
    fontWeight: 600,
    marginBottom: '4px',
  },
  itemMeta: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
  },
  statusTag: {
    padding: '2px 8px',
    borderRadius: '4px',
    fontSize: '12px',
    fontWeight: 600,
  },
  dateText: {
    fontSize: '12px',
    color: 'var(--text-secondary)',
  },
  itemProgress: {
    display: 'flex',
    alignItems: 'center',
    gap: '8px',
    minWidth: '100px',
  },
  miniProgress: {
    width: '60px',
    height: '4px',
    background: '#e0e0e0',
    borderRadius: '2px',
    overflow: 'hidden',
  },
  miniProgressFill: {
    height: '100%',
    background: 'var(--primary)',
    borderRadius: '2px',
    transition: 'width 0.3s',
  },
  progressPercent: {
    fontSize: '12px',
    color: 'var(--text-secondary)',
    fontWeight: 600,
  },
  arrow: {
    fontSize: '18px',
    color: 'var(--text-secondary)',
  },
  emptyState: {
    padding: '60px 24px',
    textAlign: 'center',
  },
  spinner: {
    width: '32px',
    height: '32px',
    margin: '0 auto 12px',
    border: '3px solid var(--border)',
    borderTopColor: 'var(--primary)',
    borderRadius: '50%',
    animation: 'spin 1s linear infinite',
  },
  retryBtn: {
    marginTop: '12px',
    padding: '8px 16px',
    borderRadius: '6px',
    border: '1px solid var(--border)',
    background: '#fff',
    cursor: 'pointer',
    fontSize: '13px',
  },
};

export default HistoryList;
