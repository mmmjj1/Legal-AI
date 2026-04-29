import { CaseInputRequest, AnalysisResultResponse } from './types';

const API_BASE = '/api/v1';

export async function submitAnalysis(request: CaseInputRequest): Promise<{ analysisId: string; message: string }> {
  const res = await fetch(`${API_BASE}/analysis/submit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(request),
  });
  if (!res.ok) throw new Error('提交失败');
  return res.json();
}

export async function getAnalysisResult(analysisId: string): Promise<AnalysisResultResponse> {
  const res = await fetch(`${API_BASE}/analysis/${analysisId}`);
  if (!res.ok) throw new Error('获取结果失败');
  return res.json();
}

export async function listAnalyses(): Promise<AnalysisResultResponse[]> {
  const res = await fetch(`${API_BASE}/analysis/list`);
  if (!res.ok) throw new Error('获取列表失败');
  return res.json();
}

export async function checkHealth(): Promise<{ status: string }> {
  const res = await fetch('/api/health');
  return res.json();
}
