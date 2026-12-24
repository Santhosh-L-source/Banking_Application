import { useState } from 'react';
import { Copy, Check, Eye, Lock, Unlock } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { formatINR, maskAccountNumber } from '@/lib/utils';
import type { BankAccount } from '@/types/banking';

interface AccountCardProps {
  account: BankAccount;
  onInspect?: (account: BankAccount) => void;
  onToggleBlock?: (account: BankAccount) => void;
}

export function AccountCard({ account, onInspect, onToggleBlock }: AccountCardProps) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(account.accountNumber);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // Clipboard may be unavailable in test environments
    }
  };

  const statusVariant =
    account.status === 'ACTIVE'
      ? 'success'
      : account.status === 'BLOCKED'
      ? 'danger'
      : 'neutral';

  return (
    <Card className="flex flex-col justify-between transition-shadow hover:shadow-md">
      <CardHeader className="pb-3">
        <div className="flex items-center justify-between gap-2">
          <CardTitle className="text-sm font-semibold uppercase tracking-wide text-muted-foreground">
            {account.accountType} Account
          </CardTitle>
          <Badge variant={statusVariant}>{account.status}</Badge>
        </div>
        <div className="mt-2 flex items-center gap-2">
          <span className="font-mono text-sm font-medium">
            {maskAccountNumber(account.accountNumber)}
          </span>
          <button
            type="button"
            onClick={handleCopy}
            aria-label={`Copy account number ${account.accountNumber}`}
            className="rounded p-1 text-muted-foreground hover:bg-muted hover:text-foreground"
          >
            {copied ? (
              <Check className="h-3.5 w-3.5 text-emerald-600" />
            ) : (
              <Copy className="h-3.5 w-3.5" />
            )}
          </button>
        </div>
      </CardHeader>
      <CardContent>
        <p className="text-xs text-muted-foreground">Available Balance</p>
        <p className="mt-1 text-2xl font-bold tracking-tight">{formatINR(account.balance)}</p>
        {(onInspect || onToggleBlock) && (
          <div className="mt-4 flex flex-wrap gap-2">
            {onInspect && (
              <Button size="sm" variant="outline" onClick={() => onInspect(account)}>
                <Eye className="h-3.5 w-3.5" /> Details
              </Button>
            )}
            {onToggleBlock && account.status !== 'CLOSED' && (
              <Button
                size="sm"
                variant={account.status === 'BLOCKED' ? 'accent' : 'secondary'}
                onClick={() => onToggleBlock(account)}
              >
                {account.status === 'BLOCKED' ? (
                  <>
                    <Unlock className="h-3.5 w-3.5" /> Unblock
                  </>
                ) : (
                  <>
                    <Lock className="h-3.5 w-3.5" /> Block
                  </>
                )}
              </Button>
            )}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
