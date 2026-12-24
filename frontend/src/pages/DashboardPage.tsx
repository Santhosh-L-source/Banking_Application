import { Link } from 'react-router-dom';
import {
  Wallet,
  ArrowDownLeft,
  ArrowUpRight,
  PiggyBank,
  CreditCard,
  Send,
  Bot,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import { useAuthStore } from '@/store/authStore';
import {
  useUserAccounts,
  useAccountTransactions,
  computeMonthlyMetrics,
  deriveFraudAlerts,
} from '@/hooks/useBankingData';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Skeleton } from '@/components/ui/Skeleton';
import { TransactionTable } from '@/components/banking/TransactionTable';
import { formatINR } from '@/lib/utils';

const CHART_COLORS = ['#0f294a', '#10b981', '#f59e0b'];

export function DashboardPage() {
  const user = useAuthStore((s) => s.user);
  const { data: accounts = [], isLoading: accountsLoading } = useUserAccounts();
  const primaryAccountId = accounts[0]?.id;
  const { data: transactions = [], isLoading: txLoading } =
    useAccountTransactions(primaryAccountId);

  const metrics = computeMonthlyMetrics(accounts, transactions);
  const alerts = deriveFraudAlerts(transactions);

  const cashFlowData = [
    { name: 'Income', amount: metrics.monthlyIncome },
    { name: 'Expenses', amount: metrics.monthlyExpenses },
    { name: 'Savings', amount: metrics.totalSavings },
  ];

  const typeCounts = ['DEPOSIT', 'WITHDRAW', 'TRANSFER'].map((type) => ({
    name: type,
    value: transactions
      .filter((t) => t.type === type && t.status === 'SUCCESS')
      .reduce((s, t) => s + t.amount, 0),
  }));

  const isLoading = accountsLoading || txLoading;

  return (
    <div className="space-y-6">
      {/* Header & Quick Actions */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            Welcome back, {user?.name || 'Customer'}
          </h1>
          <p className="text-sm text-muted-foreground">
            Overview of your balances, cash flow, and multi-agent alerts.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/transfer">
            <Button variant="accent">
              <Send className="h-4 w-4" /> Quick Transfer
            </Button>
          </Link>
          <Link to="/assistant">
            <Button variant="outline">
              <Bot className="h-4 w-4" /> Ask AI Assistant
            </Button>
          </Link>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center justify-between text-xs font-medium text-muted-foreground">
              Total Balance <Wallet className="h-4 w-4 text-primary" />
            </CardTitle>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-7 w-28" />
            ) : (
              <p className="text-xl font-bold">{formatINR(metrics.totalBalance)}</p>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center justify-between text-xs font-medium text-muted-foreground">
              Monthly Income <ArrowDownLeft className="h-4 w-4 text-emerald-600" />
            </CardTitle>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-7 w-24" />
            ) : (
              <p className="text-xl font-bold text-emerald-600 dark:text-emerald-400">
                {formatINR(metrics.monthlyIncome)}
              </p>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center justify-between text-xs font-medium text-muted-foreground">
              Monthly Expenses <ArrowUpRight className="h-4 w-4 text-destructive" />
            </CardTitle>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-7 w-24" />
            ) : (
              <p className="text-xl font-bold">{formatINR(metrics.monthlyExpenses)}</p>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center justify-between text-xs font-medium text-muted-foreground">
              Total Savings <PiggyBank className="h-4 w-4 text-accent" />
            </CardTitle>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-7 w-24" />
            ) : (
              <p className="text-xl font-bold">{formatINR(metrics.totalSavings)}</p>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center justify-between text-xs font-medium text-muted-foreground">
              Active Accounts <CreditCard className="h-4 w-4 text-primary" />
            </CardTitle>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <Skeleton className="h-7 w-12" />
            ) : (
              <p className="text-xl font-bold">{metrics.activeAccounts}</p>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Charts */}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Income vs Expenses</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={cashFlowData}>
                <XAxis dataKey="name" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip formatter={(v: number) => formatINR(v)} />
                <Bar dataKey="amount" fill="#10b981" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Activity Breakdown</CardTitle>
          </CardHeader>
          <CardContent className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={typeCounts}
                  dataKey="value"
                  nameKey="name"
                  innerRadius={50}
                  outerRadius={80}
                >
                  {typeCounts.map((entry, idx) => (
                    <Cell key={entry.name} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={(v: number) => formatINR(v)} />
              </PieChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      </div>

      {/* Alerts & Recommendations */}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <ShieldAlert className="h-4 w-4 text-amber-600" /> Security Alerts
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-2 text-sm">
            {alerts.length === 0 ? (
              <p className="text-muted-foreground">No suspicious activity detected.</p>
            ) : (
              alerts.slice(0, 3).map((alert) => (
                <div key={alert.id} className="rounded-md border p-3">
                  <p className="font-semibold">{alert.title}</p>
                  <p className="text-xs text-muted-foreground">{alert.description}</p>
                </div>
              ))
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-accent" /> Financial Recommendations
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-2 text-sm text-muted-foreground">
            <p>
              • Keep at least 20% of monthly inflows in your Savings account for liquidity.
            </p>
            <p>
              • Use the AI Assistant to ask Financial Agent for personalized expense breakdowns.
            </p>
          </CardContent>
        </Card>
      </div>

      {/* Recent Transactions */}
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold">Recent Transactions</h2>
          <Link to="/transactions" className="text-sm font-medium text-primary hover:underline">
            View all
          </Link>
        </div>
        <TransactionTable transactions={transactions.slice(0, 5)} />
      </div>
    </div>
  );
}
