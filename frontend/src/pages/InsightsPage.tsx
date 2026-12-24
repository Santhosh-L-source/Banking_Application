import { useMemo, useState } from 'react';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  BarChart,
  Bar,
  PieChart,
  Pie,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  Cell,
} from 'recharts';
import { Sparkles } from 'lucide-react';
import { useUserAccounts, useAccountTransactions, computeMonthlyMetrics } from '@/hooks/useBankingData';
import { agentService } from '@/api/agentService';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { formatINR } from '@/lib/utils';
import type { ApiError } from '@/api/client';

type Period = 'weekly' | 'monthly' | 'quarterly' | 'yearly';
const COLORS = ['#0f294a', '#10b981', '#f59e0b'];

export function InsightsPage() {
  const { data: accounts = [] } = useUserAccounts();
  const primaryAccountId = accounts[0]?.id;
  const { data: transactions = [] } = useAccountTransactions(primaryAccountId);

  const [period, setPeriod] = useState<Period>('monthly');
  const [aiInsight, setAiInsight] = useState<string | null>(null);
  const [loadingInsight, setLoadingInsight] = useState(false);

  const metrics = computeMonthlyMetrics(accounts, transactions);

  const filteredTx = useMemo(() => {
    const days =
      period === 'weekly' ? 7 : period === 'monthly' ? 30 : period === 'quarterly' ? 90 : 365;
    const cutoff = Date.now() - days * 86400000;
    return transactions.filter((t) => new Date(t.createdAt).getTime() >= cutoff);
  }, [transactions, period]);

  const series = useMemo(() => {
    const map = new Map<string, { label: string; income: number; expense: number }>();
    for (const tx of filteredTx) {
      if (tx.status !== 'SUCCESS') continue;
      const label = new Date(tx.createdAt).toLocaleDateString('en-IN', {
        month: 'short',
        day: 'numeric',
      });
      const cur = map.get(label) ?? { label, income: 0, expense: 0 };
      if (tx.type === 'DEPOSIT') cur.income += tx.amount;
      else cur.expense += tx.amount;
      map.set(label, cur);
    }
    return Array.from(map.values());
  }, [filteredTx]);

  const categoryData = ['DEPOSIT', 'WITHDRAW', 'TRANSFER'].map((type) => ({
    name: type,
    value: filteredTx
      .filter((t) => t.type === type && t.status === 'SUCCESS')
      .reduce((s, t) => s + t.amount, 0),
  }));

  const savingsRate =
    metrics.monthlyIncome > 0
      ? Math.max(0, Math.round(((metrics.monthlyIncome - metrics.monthlyExpenses) / metrics.monthlyIncome) * 100))
      : 0;

  const fetchAiInsights = async () => {
    if (!primaryAccountId) return;
    setLoadingInsight(true);
    try {
      const res = await agentService.chat('Analyse my monthly spending and suggest savings tips.', primaryAccountId);
      setAiInsight(res.response);
    } catch (err) {
      const apiErr = err as ApiError;
      setAiInsight(`Unable to fetch AI insights: ${apiErr.message}`);
    } finally {
      setLoadingInsight(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Financial Insights</h1>
          <p className="text-sm text-muted-foreground">
            Cash-flow trends, spending breakdown, and Financial Agent recommendations.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {(['weekly', 'monthly', 'quarterly', 'yearly'] as const).map((p) => (
            <Button
              key={p}
              size="sm"
              variant={period === p ? 'default' : 'outline'}
              onClick={() => setPeriod(p)}
            >
              {p.charAt(0).toUpperCase() + p.slice(1)}
            </Button>
          ))}
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-xs text-muted-foreground">Savings Rate</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-bold text-emerald-600 dark:text-emerald-400">
              {savingsRate}%
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-xs text-muted-foreground">Monthly Inflow</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-bold">{formatINR(metrics.monthlyIncome)}</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-xs text-muted-foreground">Monthly Outflow</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-bold">{formatINR(metrics.monthlyExpenses)}</p>
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Income vs Expense Trend (Line)</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={series}>
                <XAxis dataKey="label" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip formatter={(v: number) => formatINR(v)} />
                <Line type="monotone" dataKey="income" stroke="#10b981" strokeWidth={2} />
                <Line type="monotone" dataKey="expense" stroke="#0f294a" strokeWidth={2} />
              </LineChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Period Comparison (Bar)</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={series}>
                <XAxis dataKey="label" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip formatter={(v: number) => formatINR(v)} />
                <Bar dataKey="income" fill="#10b981" />
                <Bar dataKey="expense" fill="#0f294a" />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Category Breakdown (Donut)</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={categoryData} dataKey="value" nameKey="name" innerRadius={45} outerRadius={80}>
                  {categoryData.map((c, idx) => (
                    <Cell key={c.name} fill={COLORS[idx % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={(v: number) => formatINR(v)} />
              </PieChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Cumulative Cash Flow (Area)</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={series}>
                <XAxis dataKey="label" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip formatter={(v: number) => formatINR(v)} />
                <Area type="monotone" dataKey="income" stroke="#10b981" fill="#10b981" fillOpacity={0.25} />
              </AreaChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-accent" /> AI Financial Insights
          </CardTitle>
          <Button size="sm" variant="accent" disabled={loadingInsight || !primaryAccountId} onClick={fetchAiInsights}>
            {loadingInsight ? 'Analysing...' : 'Generate AI Insights'}
          </Button>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          {aiInsight ?? 'Click "Generate AI Insights" to run Financial Agent analysis on your account.'}
        </CardContent>
      </Card>
    </div>
  );
}
