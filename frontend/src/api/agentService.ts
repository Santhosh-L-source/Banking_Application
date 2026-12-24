import { apiClient } from '@/api/client';
import type { AgentChatResponse, AgentTimelineItem } from '@/types/banking';

const AGENT_TIMELINE_LABELS: Record<string, string> = {
  ACCOUNT: 'Account Agent — Retrieving account details & balance',
  TRANSACTION: 'Transaction Agent — Retrieving transaction history',
  FRAUD: 'Fraud Agent — Analysing risk indicators',
  FINANCIAL: 'Financial Agent — Analysing expenses & cash flow',
  SUPPORT: 'Support Agent — Preparing banking guidance',
};

export function buildAgentTimeline(agentsUsed: string[]): AgentTimelineItem[] {
  if (!agentsUsed || agentsUsed.length === 0) return [];
  return [
    { agent: 'SUPERVISOR', action: 'Supervisor Agent — Request understood', status: 'completed' },
    ...agentsUsed.map((agent) => ({
      agent,
      action: AGENT_TIMELINE_LABELS[agent] ?? `${agent} Agent — Executed`,
      status: 'completed' as const,
    })),
    { agent: 'SUPERVISOR', action: 'Supervisor Agent — Preparing final response', status: 'completed' },
  ];
}

export const agentService = {
  async chat(message: string, accountId: number): Promise<AgentChatResponse> {
    const { data } = await apiClient.post<AgentChatResponse>(
      '/api/agent/chat',
      { message, accountId },
      { timeout: 45000 }
    );
    return data;
  },
};
