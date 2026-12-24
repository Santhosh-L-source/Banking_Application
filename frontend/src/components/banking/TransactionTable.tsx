import { Badge } from '@/components/ui/Badge';
import { formatDateTime, formatINR } from '@/lib/utils';
import type { BankTransaction } from '@/types/banking';

interface TransactionTableProps {
  transactions: BankTransaction[];
  onSelect?: (tx: BankTransaction) => void;
  emptyMessage?: string;
}

export function TransactionTable({
  transactions,
  onSelect,
  emptyMessage = 'No transactions found.',
}: TransactionTableProps) {
  if (transactions.length === 0) {
    return (
      <div className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
        {emptyMessage}
      </div>
    );
  }

  return (
    <div className="overflow-x-auto rounded-lg border bg-card">
      <table className="w-full text-left text-sm">
        <thead className="border-b bg-muted/50 text-xs uppercase text-muted-foreground">
          <tr>
            <th className="px-4 py-3">ID</th>
            <th className="px-4 py-3">Type</th>
            <th className="px-4 py-3">Status</th>
            <th className="px-4 py-3">Amount</th>
            <th className="px-4 py-3">Date</th>
          </tr>
        </thead>
        <tbody className="divide-y">
          {transactions.map((tx) => {
            const statusVariant =
              tx.status === 'SUCCESS'
                ? 'success'
                : tx.status === 'FAILED'
                ? 'danger'
                : 'warning';
            const isCredit = tx.type === 'DEPOSIT';

            return (
              <tr
                key={tx.id}
                onClick={() => onSelect?.(tx)}
                className={onSelect ? 'cursor-pointer hover:bg-muted/40' : undefined}
              >
                <td className="px-4 py-3 font-mono text-xs">#{tx.id}</td>
                <td className="px-4 py-3 font-medium">{tx.type}</td>
                <td className="px-4 py-3">
                  <Badge variant={statusVariant}>{tx.status}</Badge>
                </td>
                <td
                  className={`px-4 py-3 font-semibold ${
                    isCredit ? 'text-emerald-600 dark:text-emerald-400' : ''
                  }`}
                >
                  {isCredit ? '+' : '-'}
                  {formatINR(tx.amount)}
                </td>
                <td className="px-4 py-3 text-xs text-muted-foreground">
                  {formatDateTime(tx.createdAt)}
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
