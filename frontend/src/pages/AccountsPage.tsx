import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Plus, Wallet } from 'lucide-react';
import { useUserAccounts } from '@/hooks/useBankingData';
import { accountService } from '@/api/accountService';
import { useAuthStore } from '@/store/authStore';
import { useUiStore } from '@/store/uiStore';
import { AccountCard } from '@/components/banking/AccountCard';
import { Button } from '@/components/ui/Button';
import { Modal } from '@/components/ui/Modal';
import { Skeleton } from '@/components/ui/Skeleton';
import { formatDateTime, formatINR } from '@/lib/utils';
import type { AccountType, BankAccount } from '@/types/banking';
import type { ApiError } from '@/api/client';

export function AccountsPage() {
  const user = useAuthStore((s) => s.user);
  const addToast = useUiStore((s) => s.addToast);
  const queryClient = useQueryClient();
  const { data: accounts = [], isLoading } = useUserAccounts();

  const [filter, setFilter] = useState<'ALL' | AccountType>('ALL');
  const [createOpen, setCreateOpen] = useState(false);
  const [newType, setNewType] = useState<AccountType>('SAVINGS');
  const [selectedAccount, setSelectedAccount] = useState<BankAccount | null>(null);

  const createMutation = useMutation({
    mutationFn: () => accountService.createAccount(user!.id, newType),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['accounts', user?.id] });
      setCreateOpen(false);
      addToast({
        title: 'Account created',
        description: `${created.accountType} account opened successfully.`,
        variant: 'success',
      });
    },
    onError: (err: ApiError) => {
      addToast({ title: 'Creation failed', description: err.message, variant: 'error' });
    },
  });

  const toggleBlockMutation = useMutation({
    mutationFn: (acc: BankAccount) =>
      acc.status === 'BLOCKED'
        ? accountService.unblockAccount(acc.id)
        : accountService.blockAccount(acc.id),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['accounts', user?.id] });
      addToast({
        title: `Account ${updated.status.toLowerCase()}`,
        variant: 'success',
      });
    },
    onError: (err: ApiError) => {
      addToast({ title: 'Action failed', description: err.message, variant: 'error' });
    },
  });

  const filtered =
    filter === 'ALL' ? accounts : accounts.filter((a) => a.accountType === filter);

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">My Accounts</h1>
          <p className="text-sm text-muted-foreground">
            Manage your Savings and Current accounts.
          </p>
        </div>
        <Button variant="accent" onClick={() => setCreateOpen(true)}>
          <Plus className="h-4 w-4" /> Open New Account
        </Button>
      </div>

      <div className="flex gap-2">
        {(['ALL', 'SAVINGS', 'CURRENT'] as const).map((tab) => (
          <Button
            key={tab}
            size="sm"
            variant={filter === tab ? 'default' : 'outline'}
            onClick={() => setFilter(tab)}
          >
            {tab}
          </Button>
        ))}
      </div>

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <Skeleton key={i} className="h-48 w-full" />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <div className="flex flex-col items-center justify-center gap-3 rounded-xl border border-dashed p-12 text-center">
          <Wallet className="h-8 w-8 text-muted-foreground" />
          <p className="text-sm text-muted-foreground">No accounts found for this filter.</p>
          <Button size="sm" variant="accent" onClick={() => setCreateOpen(true)}>
            Create Account
          </Button>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((acc) => (
            <AccountCard
              key={acc.id}
              account={acc}
              onInspect={setSelectedAccount}
              onToggleBlock={(a) => toggleBlockMutation.mutate(a)}
            />
          ))}
        </div>
      )}

      {/* Create Account Modal */}
      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Open New Bank Account"
      >
        <div className="space-y-4">
          <div>
            <label htmlFor="accountType" className="mb-1.5 block text-sm font-medium">
              Account Type
            </label>
            <select
              id="accountType"
              value={newType}
              onChange={(e) => setNewType(e.target.value as AccountType)}
              className="flex h-10 w-full rounded-md border border-input bg-card px-3 text-sm"
            >
              <option value="SAVINGS">SAVINGS</option>
              <option value="CURRENT">CURRENT</option>
            </select>
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              Cancel
            </Button>
            <Button
              variant="accent"
              disabled={createMutation.isPending}
              onClick={() => createMutation.mutate()}
            >
              {createMutation.isPending ? 'Creating...' : 'Create Account'}
            </Button>
          </div>
        </div>
      </Modal>

      {/* Account Details Modal */}
      <Modal
        open={Boolean(selectedAccount)}
        onClose={() => setSelectedAccount(null)}
        title="Account Details"
      >
        {selectedAccount && (
          <dl className="space-y-3 text-sm">
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Account ID</dt>
              <dd className="font-mono">#{selectedAccount.id}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Account Number</dt>
              <dd className="font-mono">{selectedAccount.accountNumber}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Type</dt>
              <dd className="font-medium">{selectedAccount.accountType}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Status</dt>
              <dd className="font-medium">{selectedAccount.status}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Available Balance</dt>
              <dd className="font-bold">{formatINR(selectedAccount.balance)}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-muted-foreground">Opened On</dt>
              <dd>{formatDateTime(selectedAccount.createdAt)}</dd>
            </div>
          </dl>
        )}
      </Modal>
    </div>
  );
}
