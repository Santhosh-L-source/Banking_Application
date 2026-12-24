import { Link } from 'react-router-dom';
import {
  Bot,
  ShieldCheck,
  TrendingUp,
  ArrowRight,
  Layers,
  Lock,
  Activity,
  Moon,
  Sun,
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { useUiStore } from '@/store/uiStore';

const AGENTS = [
  { name: 'Supervisor Agent', desc: 'Routes every request to the exact specialist agents needed.' },
  { name: 'Account Agent', desc: 'Retrieves real-time balances and account status securely.' },
  { name: 'Transaction Agent', desc: 'Inspects deposits, withdrawals, and transfer ledgers.' },
  { name: 'Financial Agent', desc: 'Breaks down monthly spending, savings, and cash flow.' },
  { name: 'Fraud Agent', desc: 'Flags high-value anomalies and repeated failed attempts.' },
  { name: 'Support Agent', desc: 'Guides you through banking workflows and policies.' },
];

export function LandingPage() {
  const { darkMode, toggleDarkMode } = useUiStore();

  return (
    <div className="min-h-screen bg-background text-foreground">
      {/* Top Navbar */}
      <header className="sticky top-0 z-40 border-b bg-card/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
          <Link to="/" className="text-xl font-bold tracking-tight text-primary dark:text-foreground">
            BankMind<span className="text-accent">-AI</span>
          </Link>
          <div className="flex items-center gap-2 sm:gap-3">
            <Button
              variant="ghost"
              size="icon"
              onClick={toggleDarkMode}
              aria-label="Toggle theme"
            >
              {darkMode ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
            <Link to="/login">
              <Button variant="outline" size="sm">
                Sign In
              </Button>
            </Link>
            <Link to="/register">
              <Button variant="accent" size="sm">
                Get Started
              </Button>
            </Link>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-24">
        <div className="max-w-3xl space-y-6">
          <span className="inline-flex items-center gap-2 rounded-full border bg-card px-3 py-1 text-xs font-semibold text-accent">
            <Bot className="h-3.5 w-3.5" /> Multi-Agent Banking Platform
          </span>
          <h1 className="text-4xl font-bold tracking-tight sm:text-5xl">
            Your Money. Your Intelligence. Your Bank.
          </h1>
          <p className="text-lg text-muted-foreground">
            BankMind-AI unifies microservice banking with six coordinated AI agents to manage
            accounts, execute verified INR transfers, monitor fraud risks, and surface real-time
            financial insights.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link to="/register">
              <Button size="lg" variant="accent">
                Open Your Account <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
            <Link to="/login">
              <Button size="lg" variant="outline">
                Sign In to Dashboard
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Multi-Agent Capabilities */}
      <section className="border-t bg-card/50 py-16">
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <h2 className="text-2xl font-bold">Six Specialized Banking Agents</h2>
          <p className="mt-2 text-sm text-muted-foreground">
            Orchestrated via Spring AI and API Gateway with strict account-ownership authorization.
          </p>
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {AGENTS.map((agent) => (
              <Card key={agent.name}>
                <CardHeader>
                  <CardTitle className="flex items-center gap-2 text-base">
                    <Layers className="h-4 w-4 text-accent" />
                    {agent.name}
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <p className="text-sm text-muted-foreground">{agent.desc}</p>
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
      </section>

      {/* Intelligence & Security */}
      <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
        <div className="grid gap-6 md:grid-cols-3">
          <Card>
            <CardHeader>
              <TrendingUp className="h-6 w-6 text-accent" />
              <CardTitle className="pt-2">Financial Intelligence</CardTitle>
            </CardHeader>
            <CardContent className="text-sm text-muted-foreground">
              Interactive INR cash-flow charts, category breakdowns, savings ratios, and budget tracking.
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <ShieldCheck className="h-6 w-6 text-primary dark:text-accent" />
              <CardTitle className="pt-2">Zero-Trust Authorization</CardTitle>
            </CardHeader>
            <CardContent className="text-sm text-muted-foreground">
              JWT-backed API Gateway routing, masked account numbers, and explicit confirmation for every transfer.
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <Activity className="h-6 w-6 text-accent" />
              <CardTitle className="pt-2">How It Works</CardTitle>
            </CardHeader>
            <CardContent className="text-sm text-muted-foreground">
              1. Sign in via Auth Service · 2. Manage accounts & transfers · 3. Ask the AI Assistant anytime.
            </CardContent>
          </Card>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t bg-card py-8">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-4 text-xs text-muted-foreground sm:flex-row sm:px-6">
          <div className="flex items-center gap-2">
            <Lock className="h-3.5 w-3.5 text-accent" />
            <span>BankMind-AI — Intelligent Multi-Agent Banking Platform</span>
          </div>
          <span>All requests routed through Spring Cloud API Gateway</span>
        </div>
      </footer>
    </div>
  );
}
