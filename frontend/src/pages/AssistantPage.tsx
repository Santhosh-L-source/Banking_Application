import { useState } from 'react';
import ReactMarkdown from 'react-markdown';
import { Bot, Plus, Send, RotateCcw, Sparkles, CheckCircle2 } from 'lucide-react';
import { useUserAccounts } from '@/hooks/useBankingData';
import { agentService, buildAgentTimeline } from '@/api/agentService';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Badge } from '@/components/ui/Badge';
import type { ChatMessage, ConversationThread } from '@/types/banking';
import type { ApiError } from '@/api/client';

const SUGGESTED_PROMPTS = [
  'What is my account balance?',
  'Show my last five transactions.',
  'Analyse my monthly spending.',
  'Identify suspicious transactions.',
  'Help me create a savings account.',
  'Compare my income and expenses.',
  'How can I reduce unnecessary expenses?',
];

function createNewThread(accountId: number): ConversationThread {
  return {
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
    title: 'New Conversation',
    accountId,
    messages: [],
    updatedAt: new Date().toISOString(),
  };
}

export function AssistantPage() {
  const { data: accounts = [] } = useUserAccounts();
  const defaultAccountId = accounts[0]?.id ?? 1;

  const [threads, setThreads] = useState<ConversationThread[]>(() => [
    createNewThread(defaultAccountId),
  ]);
  const [activeId, setActiveId] = useState<string>(() => threads[0].id);
  const [selectedAccountId, setSelectedAccountId] = useState<number>(defaultAccountId);
  const [prompt, setPrompt] = useState('');
  const [loading, setLoading] = useState(false);

  const activeThread = threads.find((t) => t.id === activeId) ?? threads[0];
  const effectiveAccountId = accounts.some((a) => a.id === selectedAccountId)
    ? selectedAccountId
    : defaultAccountId;

  const updateActiveMessages = (updater: (msgs: ChatMessage[]) => ChatMessage[], title?: string) => {
    setThreads((prev) =>
      prev.map((t) =>
        t.id === activeThread.id
          ? {
              ...t,
              title: title ?? t.title,
              messages: updater(t.messages),
              updatedAt: new Date().toISOString(),
            }
          : t
      )
    );
  };

  const sendMessage = async (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || loading) return;

    const userMsg: ChatMessage = {
      id: `u-${Date.now()}`,
      role: 'user',
      content: trimmed,
      timestamp: new Date().toISOString(),
    };

    const nextTitle =
      activeThread.messages.length === 0
        ? trimmed.slice(0, 36) + (trimmed.length > 36 ? '...' : '')
        : undefined;

    updateActiveMessages((msgs) => [...msgs, userMsg], nextTitle);
    setPrompt('');
    setLoading(true);

    try {
      const res = await agentService.chat(trimmed, effectiveAccountId);
      const botMsg: ChatMessage = {
        id: `a-${Date.now()}`,
        role: 'assistant',
        content: res.response,
        agentsUsed: res.agentsUsed,
        executionMode: res.executionMode,
        sources: res.sources ?? [],
        timeline: buildAgentTimeline(res.agentsUsed),
        timestamp: new Date().toISOString(),
      };
      updateActiveMessages((msgs) => [...msgs, botMsg]);
    } catch (err) {
      const apiErr = err as ApiError;
      const errMsg: ChatMessage = {
        id: `e-${Date.now()}`,
        role: 'assistant',
        content: apiErr.message || 'Unable to reach AI Assistant.',
        timestamp: new Date().toISOString(),
        error: true,
        retryPrompt: trimmed,
      };
      updateActiveMessages((msgs) => [...msgs, errMsg]);
    } finally {
      setLoading(false);
    }
  };

  const handleNewConversation = () => {
    const fresh = createNewThread(effectiveAccountId);
    setThreads((prev) => [fresh, ...prev]);
    setActiveId(fresh.id);
  };

  return (
    <div className="grid gap-6 lg:grid-cols-[260px_1fr]">
      {/* Conversation History */}
      <Card className="h-fit">
        <CardHeader className="pb-3">
          <div className="flex items-center justify-between">
            <CardTitle className="text-sm">Conversations</CardTitle>
            <Button size="sm" variant="accent" onClick={handleNewConversation}>
              <Plus className="h-3.5 w-3.5" /> New
            </Button>
          </div>
        </CardHeader>
        <CardContent className="space-y-1.5">
          {threads.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setActiveId(t.id)}
              className={`w-full rounded-md px-3 py-2 text-left text-xs font-medium transition-colors ${
                t.id === activeThread.id
                  ? 'bg-primary text-primary-foreground'
                  : 'hover:bg-muted text-muted-foreground'
              }`}
            >
              {t.title}
            </button>
          ))}
        </CardContent>
      </Card>

      {/* Chat Area */}
      <Card className="flex min-h-[580px] flex-col">
        <CardHeader className="flex flex-col gap-3 border-b pb-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle className="flex items-center gap-2 text-lg">
              <Bot className="h-5 w-5 text-accent" /> Multi-Agent AI Assistant
            </CardTitle>
            <p className="text-xs text-muted-foreground">
              Supervisor · Account · Transaction · Financial · Fraud · Support
            </p>
          </div>
          <select
            aria-label="Account context"
            value={effectiveAccountId}
            onChange={(e) => setSelectedAccountId(Number(e.target.value))}
            className="h-9 rounded-md border border-input bg-card px-3 text-xs"
          >
            {accounts.length > 0 ? (
              accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.accountType} (#{a.id})
                </option>
              ))
            ) : (
              <option value={1}>Account #1</option>
            )}
          </select>
        </CardHeader>

        <CardContent className="flex flex-1 flex-col justify-between gap-4 pt-4">
          <div className="flex-1 space-y-4 overflow-y-auto pr-1">
            {activeThread.messages.length === 0 ? (
              <div className="space-y-4 py-6">
                <div className="flex items-center gap-2 text-sm font-medium text-muted-foreground">
                  <Sparkles className="h-4 w-4 text-accent" /> Suggested Prompts
                </div>
                <div className="flex flex-wrap gap-2">
                  {SUGGESTED_PROMPTS.map((item) => (
                    <Button
                      key={item}
                      type="button"
                      size="sm"
                      variant="outline"
                      onClick={() => sendMessage(item)}
                    >
                      {item}
                    </Button>
                  ))}
                </div>
              </div>
            ) : (
              activeThread.messages.map((msg) => (
                <div
                  key={msg.id}
                  className={`flex flex-col gap-2 rounded-lg p-3.5 text-sm ${
                    msg.role === 'user'
                      ? 'ml-auto max-w-[82%] bg-primary text-primary-foreground'
                      : msg.error
                      ? 'mr-auto max-w-[88%] border border-destructive/40 bg-destructive/10 text-destructive'
                      : 'mr-auto max-w-[88%] border bg-muted/40'
                  }`}
                >
                  {msg.executionMode && (
                    <Badge variant="neutral">{msg.executionMode.replace('_', ' ')}</Badge>
                  )}
                  {msg.agentsUsed && msg.agentsUsed.length > 0 && (
                    <div className="flex flex-wrap gap-1.5">
                      {msg.agentsUsed.map((agent) => (
                        <Badge key={agent} variant="success">
                          {agent} AGENT
                        </Badge>
                      ))}
                    </div>
                  )}

                  <div className="prose prose-sm dark:prose-invert max-w-none">
                    <ReactMarkdown>{msg.content}</ReactMarkdown>
                  </div>

                  {msg.sources && msg.sources.length > 0 && (
                    <div className="mt-2 border-t pt-2">
                      <p className="mb-1 text-xs font-medium">Knowledge sources</p>
                      <div className="flex flex-wrap gap-1">
                        {msg.sources.map((source, index) => (
                          <Badge key={source.sourceReference || index} variant="neutral">
                            {source.documentName} · v{source.version}{source.section ? ` · ${source.section}` : ''}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  )}

                  {msg.timeline && msg.timeline.length > 0 && (
                    <div className="mt-2 space-y-1 border-t pt-2 text-xs text-muted-foreground">
                      {msg.timeline.map((step, idx) => (
                        <div key={`${step.agent}-${idx}`} className="flex items-center gap-1.5">
                          <CheckCircle2 className="h-3 w-3 text-emerald-600" />
                          <span>{step.action}</span>
                        </div>
                      ))}
                    </div>
                  )}

                  {msg.error && msg.retryPrompt && (
                    <div>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => sendMessage(msg.retryPrompt!)}
                      >
                        <RotateCcw className="h-3.5 w-3.5" /> Retry
                      </Button>
                    </div>
                  )}
                </div>
              ))
            )}

            {loading && (
              <div className="mr-auto rounded-lg border bg-muted/40 p-3 text-xs text-muted-foreground">
                Supervisor Agent is coordinating specialist agents...
              </div>
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage(prompt);
            }}
            className="flex gap-2 border-t pt-3"
          >
            <Input
              aria-label="Ask AI Assistant"
              placeholder="Ask about balances, spending, or suspicious transactions..."
              value={prompt}
              onChange={(e) => setPrompt(e.target.value)}
              disabled={loading}
            />
            <Button type="submit" variant="accent" disabled={loading || !prompt.trim()}>
              <Send className="h-4 w-4" /> Send
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
