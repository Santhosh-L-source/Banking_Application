import { useMemo, useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Search, Download, PlusCircle, MinusCircle } from 'lucide-react';
import { useUserAccounts, useAccountTransactions } from '@/hooks/useBankingData';
import { transactionService } from '@/api/transactionService';
import { useUiStore } from '@/store/uiStore';
import { TransactionTable } from '@/components/banking/TransactionTable';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { Skeleton } from '@/components/ui/Skeleton';
import { formatDateTime, formatINR } from '@/lib/utils';
import type { BankTransaction } from '@/types/banking';
import type { ApiError } from '@/api/client';

const PAGE_SIZE = 10;

export function TransactionsPage() {
  const addToast = useUiStore((s) => s.addToast);
  const queryClient = useQueryClient();
  const { data: accounts = [] } = useUserAccounts();
  const [selectedAccountId, setSelectedAccountId] = useState<number | undefined>(undefined);
  const activeAccountId = selectedAccountId ?? accounts[0]?.id;

  const { data: transactions = [], isLoading } = useAccountTransactions(activeAccountId);

  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [page, setPage] = useState(1);
  const [selectedTx, setSelectedTx] = useState<BankTransaction | null>(null);
  const [cashAction, setCashAction] = useState<'DEPOSIT' | 'WITHDRAW' | null>(null);
  const [cashAmount, setCashAmount] = useState('');

  const cashMutation = useMutation({
    mutationFn: async () => {
      const amount = Number(cashAmount);
      if (!activeAccountId || !Number.isFinite(amount) || amount <= 0) {
        throw { status: 400, message: 'Enter a valid amount greater than ₹0' };
      }
      return cashAction === 'DEPOSIT'
        ? transactionService.deposit(activeAccountId, amount)
        : transactionService.withdraw(activeAccountId, amount);
    },
    onSuccess: (tx) => {
      queryClient.invalidateQueries({ queryKey: ['transactions', activeAccountId] });
      queryClient.invalidateQueries({ queryKey: ['accounts'] });
      setCashAction(null);
      setCashAmount('');
      addToast({
        title: `${tx.type} ${tx.status}`,
        description: formatINR(tx.amount),
        variant: 'success',
      });
    },
    onError: (err: ApiError) => {
      addToast({ title: 'Transaction failed', description: err.message, variant: 'error' });
    },
  });

  const filtered = useMemo(() => {
    return transactions.filter((tx) => {
      if (typeFilter !== 'ALL' && tx.type !== typeFilter) return false;
      if (statusFilter !== 'ALL' && tx.status !== statusFilter) return false;
      if (search.trim()) {
        const q = search.trim().toLowerCase();
        const match =
          String(tx.id).includes(q) ||
          tx.type.toLowerCase().includes(q) ||
          tx.status.toLowerCase().includes(q) ||
          String(tx.amount).includes(q);
        if (!match) return false;
      }
      if (fromDate) {
        if (new Date(tx.createdAt) < new Date(fromDate)) return false;
      }
      if (toDate) {
        const end = new Date(toDate);
        end.setHours(23, 59, 59, 999);
        if (new Date(tx.createdAt) > end) return false;
      }
      return true;
    });
  }, [transactions, typeFilter, statusFilter, search, fromDate, toDate]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const paginated = filtered.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

  const handleDownloadStatement = async () => {
    if (!activeAccountId) return;
    try {
      const text = await transactionService.downloadEStatement(activeAccountId);
      const blob = new Blob([text], { type: 'text/plain' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `estatement-account-${activeAccountId}.txt`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      const apiErr = err as ApiError;
      addToast({ title: 'Download failed', description: apiErr.message, variant: 'error' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Transactions</h1>
          <p className="text-sm text-muted-foreground">
            Search, filter, deposit, withdraw, and inspect receipts.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button variant="accent" size="sm" onClick={() => setCashAction('DEPOSIT')}>
            <PlusCircle className="h-4 w-4" /> Deposit
          </Button>
          <Button variant="outline" size="sm" onClick={() => setCashAction('WITHDRAW')}>
            <MinusCircle className="h-4 w-4" /> Withdraw
          </Button>
          <Button variant="secondary" size="sm" onClick={handleDownloadStatement}>
            <Download className="h-4 w-4" /> E-Statement
          </Button>
        </div>
      </div>

      {/* Filters */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <select
          aria-label="Select account"
          value={activeAccountId ?? ''}
          onChange={(e) => {
            setSelectedAccountId(Number(e.target.value));
            setPage(1);
          }}
          className="flex h-10 rounded-md border border-input bg-card px-3 text-sm"
        >
          {accounts.map((a) => (
            <option key={a.id} value={a.id}>
              {a.accountType} (#{a.id})
            </option>
          ))}
        </select>

        <div className="relative">
          <Search className="absolute left-3 top-3 h-4 w-4 text-muted-foreground" />
          <Input
            aria-label="Search transactions"
            placeholder="Search ID, amount, type..."
            className="pl-9"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(1);
            }}
          />
        </div>

        <select
          aria-label="Filter by type"
          value={typeFilter}
          onChange={(e) => {
            setTypeFilter(e.target.value);
            setPage(1);
          }}
          className="flex h-10 rounded-md border border-input bg-card px-3 text-sm"
        >
          <option value="ALL">All Types</option>
          <option value="DEPOSIT">DEPOSIT</option>
          <option value="WITHDRAW">WITHDRAW</option>
          <option value="TRANSFER">TRANSFER</option>
        </select>

        <select
          aria-label="Filter by status"
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value);
            setPage(1);
          }}
          className="flex h-10 rounded-md border border-input bg-card px-3 text-sm"
        >
          <option value="ALL">All Statuses</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="PENDING">PENDING</option>
          <option value="FAILED">FAILED</option>
        </select>

        <div className="flex gap-2">
          <Input
            type="date"
            aria-label="From date"
            value={fromDate}
            onChange={(e) => setFromDate(e.target.value)}
          />
          <Input
            type="date"
            aria-label="To date"
            value={toDate}
            onChange={(e) => setToDate(e.target.value)}
          />
        </div>
      </div>

      {isLoading ? (
        <Skeleton className="h-64 w-full" />
      ) : (
        <TransactionTable transactions={paginated} onSelect={setSelectedTx} />
      )}

      {/* Pagination */}
      <div className="flex items-center justify-between text-sm">
        <span className="text-muted-foreground">
          Page {page} of {totalPages} ({filtered.length} records)
        </span>
        <div className="flex gap-2">
          <Button
            size="sm"
            variant="outline"
            disabled={page <= 1}
            onClick={() => setPage((p) => p - 1)}
          >
            Previous
          </Button>
          <Button
            size="sm"
            variant="outline"
            disabled={page >= totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </Button>
        </div>
      </div>

      {/* Transaction Receipt Modal */}
      <Modal
        open={Boolean(selectedTx)}
        onClose={() => setSelectedTx(null)}
        title="Transaction Receipt"
      >
        {selectedTx && (
          <dl className="space-y-3 text-sm">
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Transaction ID</dt>
              <dd className="font-mono">#{selectedTx.id}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Type</dt>
              <dd className="font-medium">{selectedTx.type}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Status</dt>
              <dd className="font-semibold">{selectedTx.status}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Amount</dt>
              <dd className="font-bold">{formatINR(selectedTx.amount)}</dd>
            </div>
            {selectedTx.fromAccountId && (
              <div className="flex justify-between">
                <dt className="text-muted-foreground">From Account</dt>
                <dd className="font-mono">#{selectedTx.fromAccountId}</dd>
              </div>
            )}
            {selectedTx.toAccountId && (
              <div className="flex justify-between">
                <dt className="text-muted-foreground">To Account</dt>
                <dd className="font-mono">#{selectedTx.toAccountId}</dd>
              </div>
            )}
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Timestamp</dt>
              <dd>{formatDateTime(selectedTx.createdAt)}</dd>
            </div>
          </dl>
        )}
      </Modal>

      {/* Deposit / Withdraw Modal */}
      <Modal
        open={Boolean(cashAction)}
        onClose={() => setCashAction(null)}
        title={cashAction === 'DEPOSIT' ? 'Deposit Funds' : 'Withdraw Funds'}
      >
        <div className="space-y-4">
          <div>
            <label htmlFor="cashAmount" className="mb-1.5 block text-sm font-medium">
              Amount (INR)
            </label>
            <Input
              id="cashAmount"
              type="number"
              min="1"
              placeholder="5000"
              value={cashAmount}
              onChange={(e) => setCashAmount(e.target.value)}
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setCashAction(null)}>
              Cancel
            </Button>
            <Button
              variant="accent"
              disabled={cashMutation.isPending}
              onClick={() => cashMutation.mutate()}
            >
              {cashMutation.isPending ? 'Processing...' : 'Confirm'}
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
