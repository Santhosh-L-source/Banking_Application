import { useState } from 'react';
import { ShieldAlert, Flag, Sparkles } from 'lucide-react';
import { useUserAccounts, useAccountTransactions, deriveFraudAlerts } from '@/hooks/useBankingData';
import { agentService } from '@/api/agentService';
import { useUiStore } from '@/store/uiStore';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { formatDateTime, formatINR } from '@/lib/utils';
import type { ApiError } from '@/api/client';

export function FraudPage() {
  const addToast = useUiStore((s) => s.addToast);
  const { data: accounts = [] } = useUserAccounts();
  const primaryAccountId = accounts[0]?.id;
  const { data: transactions = [] } = useAccountTransactions(primaryAccountId);

  const alerts = deriveFraudAlerts(transactions);
  const [reportedIds, setReportedIds] = useState<Record<string, boolean>>({});
  const [aiAnalysis, setAiAnalysis] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const runFraudAgent = async () => {
    if (!primaryAccountId) return;
    setLoading(true);
    try {
      const res = await agentService.chat('Identify suspicious transactions on my account.', primaryAccountId);
      setAiAnalysis(res.response);
    } catch (err) {
      const apiErr = err as ApiError;
      setAiAnalysis(`Fraud Agent unavailable: ${apiErr.message}`);
    } finally {
      setLoading(false);
    }
  };

  const handleReport = (alertId: string) => {
    setReportedIds((prev) => ({ ...prev, [alertId]: true }));
    addToast({
      title: 'Suspicious activity flagged',
      description: 'Recorded locally for security review (no dedicated backend report endpoint).',
      variant: 'success',
    });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Fraud Monitoring</h1>
          <p className="text-sm text-muted-foreground">
            Real-time transaction risk indicators and Fraud Agent analysis.
          </p>
        </div>
        <Button variant="accent" disabled={loading || !primaryAccountId} onClick={runFraudAgent}>
          <Sparkles className="h-4 w-4" /> {loading ? 'Scanning...' : 'Run Fraud Agent'}
        </Button>
      </div>

      {aiAnalysis && (
        <Card>
          <CardHeader>
            <CardTitle className="text-base">Fraud Agent Assessment</CardTitle>
          </CardHeader>
          <CardContent className="whitespace-pre-wrap text-sm text-muted-foreground">
            {aiAnalysis}
          </CardContent>
        </Card>
      )}

      <div className="space-y-3">
        <h2 className="text-lg font-semibold">Detected Risk Indicators</h2>
        {alerts.length === 0 ? (
          <Card>
            <CardContent className="p-8 text-center text-sm text-muted-foreground">
              No high-value (&gt; ₹50,000) or failed transaction alerts detected.
            </CardContent>
          </Card>
        ) : (
          alerts.map((alert) => (
            <Card key={alert.id}>
              <CardContent className="flex flex-col justify-between gap-4 p-5 sm:flex-row sm:items-center">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <ShieldAlert className="h-4 w-4 text-amber-600" />
                    <span className="font-semibold">{alert.title}</span>
                    <Badge variant={alert.severity === 'HIGH' ? 'danger' : 'warning'}>
                      {alert.severity}
                    </Badge>
                  </div>
                  <p className="text-sm text-muted-foreground">{alert.description}</p>
                  <p className="text-xs text-muted-foreground">
                    Amount: {formatINR(alert.amount)} · {formatDateTime(alert.timestamp)}
                  </p>
                </div>
                <Button
                  size="sm"
                  variant={reportedIds[alert.id] ? 'secondary' : 'outline'}
                  disabled={reportedIds[alert.id]}
                  onClick={() => handleReport(alert.id)}
                >
                  <Flag className="h-3.5 w-3.5" />
                  {reportedIds[alert.id] ? 'Reported' : 'Report'}
                </Button>
              </CardContent>
            </Card>
          ))
        )}
      </div>
    </div>
  );
}
