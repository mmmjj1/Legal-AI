import React, { useState } from 'react';

interface Props {
  onSubmit: (data: {
    title: string;
    caseDescription: string;
    caseType?: string;
    relevantParties?: string;
    additionalContext?: string;
  }) => void;
  loading: boolean;
  error: string | null;
}

const CASE_TYPES = ['民事纠纷', '刑事犯罪', '劳动争议', '合同纠纷', '侵权责任', '婚姻家庭', '知识产权', '行政诉讼', '其他'];

const CaseInput: React.FC<Props> = ({ onSubmit, loading, error }) => {
  const [title, setTitle] = useState('');
  const [caseDescription, setCaseDescription] = useState('');
  const [caseType, setCaseType] = useState('');
  const [relevantParties, setRelevantParties] = useState('');
  const [additionalContext, setAdditionalContext] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !caseDescription.trim() || caseDescription.trim().length < 20) return;
    onSubmit({ title: title.trim(), caseDescription: caseDescription.trim(), caseType, relevantParties, additionalContext });
  };

  const isValid = title.trim().length > 0 && caseDescription.trim().length >= 20;

  return (
    <div style={styles.wrapper}>
      <div style={styles.card}>
        <div style={styles.cardHeader}>
          <h2 style={styles.cardTitle}>📝 新建案件分析</h2>
          <p style={styles.cardDesc}>输入案情信息，AI 多智能体系统将为您进行全面的法律分析</p>
        </div>

        <form onSubmit={handleSubmit} style={styles.form}>
          <div style={styles.field}>
            <label style={styles.label}>案件标题 <span style={{color:'var(--error)'}}>*</span></label>
            <input
              type="text"
              value={title}
              onChange={e => setTitle(e.target.value)}
              placeholder="例如：房屋买卖合同违约纠纷"
              style={styles.input}
              maxLength={200}
            />
          </div>

          <div style={styles.field}>
            <label style={styles.label}>案情描述 <span style={{color:'var(--error)'}}>*</span></label>
            <textarea
              value={caseDescription}
              onChange={e => setCaseDescription(e.target.value)}
              placeholder="请详细描述案件经过，包括时间、地点、当事人、事件经过、诉求等...（至少20字）"
              style={{...styles.input, ...styles.textarea}}
              rows={8}
              maxLength={5000}
            />
            <span style={styles.charCount}>{caseDescription.length}/5000</span>
          </div>

          <div style={styles.row}>
            <div style={styles.fieldHalf}>
              <label style={styles.label}>案件类型</label>
              <select value={caseType} onChange={e => setCaseType(e.target.value)} style={styles.select}>
                <option value="">请选择案件类型</option>
                {CASE_TYPES.map(t => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
            <div style={styles.fieldHalf}>
              <label style={styles.label}>相关当事人</label>
              <input
                type="text"
                value={relevantParties}
                onChange={e => setRelevantParties(e.target.value)}
                placeholder="例如：张三（原告）、李四（被告）"
                style={styles.input}
              />
            </div>
          </div>

          <div style={styles.field}>
            <label style={styles.label}>补充信息</label>
            <textarea
              value={additionalContext}
              onChange={e => setAdditionalContext(e.target.value)}
              placeholder="其他有助于分析的补充信息（可选）"
              style={{...styles.input, ...styles.textarea}}
              rows={3}
            />
          </div>

          {error && (
            <div style={styles.errorBox}>
              <span>❌</span> {error}
            </div>
          )}

          <button
            type="submit"
            disabled={!isValid || loading}
            style={{
              ...styles.submitBtn,
              ...((!isValid || loading) ? styles.submitBtnDisabled : {}),
            }}
          >
            {loading ? (
              <span>⏳ 正在提交分析请求...</span>
            ) : (
              <span>🚀 启动智能分析</span>
            )}
          </button>

          {!loading && (
            <p style={styles.note}>
              提交后将依次启动：意图拆解 → RAG检索 → 法理推理 → 合规校验 四个智能体协同分析
            </p>
          )}
        </form>
      </div>

      <div style={styles.sidebar}>
        <div style={styles.infoCard}>
          <h3 style={styles.infoTitle}>🤖 多智能体分析流程</h3>
          <ol style={styles.infoList}>
            <li><strong>意图拆解 Agent</strong> — 提取法律事实与诉求</li>
            <li><strong>RAG 检索 Agent</strong> — 挂载法规与指导案例</li>
            <li><strong>法理推理 Agent</strong> — 长链思维法理映射</li>
            <li><strong>合规校验 Agent</strong> — 交叉验证防幻觉</li>
          </ol>
        </div>
        <div style={styles.infoCard}>
          <h3 style={styles.infoTitle}>💡 使用提示</h3>
          <ul style={styles.infoList}>
            <li>案情描述越详细，分析越精准</li>
            <li>系统会实时推送分析进度</li>
            <li>最终生成完整法律建议书</li>
            <li>AI建议仅供参考，不构成法律意见</li>
          </ul>
        </div>
      </div>
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  wrapper: {
    display: 'grid',
    gridTemplateColumns: '1fr 320px',
    gap: '24px',
    alignItems: 'start',
  },
  card: {
    background: 'var(--card)',
    borderRadius: 'var(--radius)',
    boxShadow: 'var(--shadow)',
    overflow: 'hidden',
  },
  cardHeader: {
    padding: '24px 28px 16px',
    borderBottom: '1px solid var(--border)',
  },
  cardTitle: {
    fontSize: '20px',
    fontWeight: 700,
    marginBottom: '4px',
  },
  cardDesc: {
    fontSize: '14px',
    color: 'var(--text-secondary)',
  },
  form: {
    padding: '24px 28px 28px',
    display: 'flex',
    flexDirection: 'column',
    gap: '20px',
  },
  field: {
    display: 'flex',
    flexDirection: 'column',
    gap: '6px',
  },
  label: {
    fontSize: '14px',
    fontWeight: 600,
    color: 'var(--text)',
  },
  input: {
    padding: '10px 14px',
    borderRadius: '8px',
    border: '1px solid var(--border)',
    fontSize: '14px',
    fontFamily: 'inherit',
    outline: 'none',
    transition: 'border-color 0.2s',
    width: '100%',
  },
  textarea: {
    resize: 'vertical',
    minHeight: '120px',
  },
  select: {
    padding: '10px 14px',
    borderRadius: '8px',
    border: '1px solid var(--border)',
    fontSize: '14px',
    fontFamily: 'inherit',
    outline: 'none',
    width: '100%',
    background: '#fff',
  },
  charCount: {
    fontSize: '12px',
    color: 'var(--text-secondary)',
    textAlign: 'right',
  },
  row: {
    display: 'grid',
    gridTemplateColumns: '1fr 1fr',
    gap: '16px',
  },
  fieldHalf: {
    display: 'flex',
    flexDirection: 'column',
    gap: '6px',
  },
  errorBox: {
    padding: '12px 16px',
    background: '#ffebee',
    color: 'var(--error)',
    borderRadius: '8px',
    fontSize: '14px',
    display: 'flex',
    alignItems: 'center',
    gap: '8px',
  },
  submitBtn: {
    padding: '14px 28px',
    background: 'linear-gradient(135deg, var(--primary), var(--primary-light))',
    color: '#fff',
    border: 'none',
    borderRadius: '10px',
    fontSize: '16px',
    fontWeight: 600,
    cursor: 'pointer',
    transition: 'all 0.3s',
    marginTop: '4px',
  },
  submitBtnDisabled: {
    opacity: 0.5,
    cursor: 'not-allowed',
  },
  note: {
    fontSize: '12px',
    color: 'var(--text-secondary)',
    textAlign: 'center',
    marginTop: '4px',
  },
  sidebar: {
    display: 'flex',
    flexDirection: 'column',
    gap: '16px',
  },
  infoCard: {
    background: 'var(--card)',
    borderRadius: 'var(--radius)',
    boxShadow: 'var(--shadow)',
    padding: '20px',
  },
  infoTitle: {
    fontSize: '15px',
    fontWeight: 600,
    marginBottom: '12px',
  },
  infoList: {
    paddingLeft: '20px',
    fontSize: '13px',
    lineHeight: '2',
    color: 'var(--text-secondary)',
  },
};

export default CaseInput;
