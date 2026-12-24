import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, ShieldCheck, ArrowRight, ArrowLeft } from 'lucide-react';
import { useUserAccounts } from '@/hooks/useBankingData';
import { transactionService } from '@/api/transactionService';
import { transferDetailsSchema } from '@/schemas/bankingSchemas';
import { useUiStore } from '@/store/uiStore';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { formatDateTime, formatINR, maskAccountNumber } from '@/lib/utils';
import type { BankTransaction } from '@/types/banking';
import type { ApiError } from '@/api/client';

export function TransferPage() {
  const queryClient = useQueryClient();
  const addToast = useUiStore((s) => s.addToast);
  const { data: accounts = [] } = useUserAccounts();

  const [step, setStep] = useState<1 | 2 | 3 | 4 | 5 | 6>(1);
  const [fromAccountId, setFromAccountId] = useState<number>(0);
  const [toAccountNumber, setToAccountNumber] = useState('');
  const [beneficiaryName, setBeneficiaryName] = useState('');
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [confirmed, setConfirmed] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [idempotencyKey] = useState(() =>
    typeof crypto !== 'undefined' && crypto.randomUUID
      ? crypto.randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2)}`
  );
  const [receipt, setReceipt] = useState<BankTransaction | null>(null);

  const selectedSource =
    accounts.find((a) => a.id === fromAccountId) ?? accounts[0] ?? null;

  const transferMutation = useMutation({
    mutationFn: () =>
      transactionService.transfer(
        {
          fromAccountId: selectedSource!.id,
          toAccountNumber: toAccountNumber.trim(),
          amount: Number(amount),
        },
        idempotencyKey
      ),
    onSuccess: (tx) => {
      setReceipt(tx);
      setStep(6);
      queryClient.invalidateQueries({ queryKey: ['accounts'] });
      queryClient.invalidateQueries({ queryKey: ['transactions'] });
      addToast({
        title: 'Transfer confirmed',
        description: `${formatINR(tx.amount)} transferred successfully.`,
        variant: 'success',
      });
    },
    onError: (err: ApiError) => {
      setValidationError(err.message || 'Transfer failed');
      addToast({ title: 'Transfer failed', description: err.message, variant: 'error' });
    },
  });

  const validateAmountAndProceed = () => {
    setValidationError(null);
    const parsed = transferDetailsSchema.safeParse({
      fromAccountId: selectedSource?.id,
      toAccountNumber,
      beneficiaryName,
      amount,
      description,
    });
    if (!parsed.success) {
      setValidationError(parsed.error.errors[0]?.message || 'Invalid transfer details');
      return;
    }
    if (selectedSource && parsed.data.amount > selectedSource.balance) {
      setValidationError('Insufficient balance in the selected source account.');
      return;
    }
    setStep(4);
  };

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Money Transfer</h1>
        <p className="text-sm text-muted-foreground">
          Step {step} of 6 · Verified via API Gateway
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>
            {step === 1 && 'Step 1: Select Source Account'}
            {step === 2 && 'Step 2: Beneficiary Details'}
            {step === 3 && 'Step 3: Amount & Description'}
            {step === 4 && 'Step 4: Review Transfer'}
            {step === 5 && 'Step 5: Explicit Confirmation'}
            {step === 6 && 'Step 6: Transfer Receipt'}
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {validationError && (
            <div role="alert" className="rounded-md border border-destructive/40 bg-destructive/10 p-3 text-xs text-destructive">
              {validationError}
            </div>
          )}

          {step === 1 && (
            <div className="space-y-3">
              <label htmlFor="sourceAccount" className="block text-sm font-medium">
                Source Account
              </label>
              <select
                id="sourceAccount"
                value={selectedSource?.id ?? ''}
                onChange={(e) => setFromAccountId(Number(e.target.value))}
                className="flex h-10 w-full rounded-md border border-input bg-card px-3 text-sm"
              >
                {accounts.map((acc) => (
                  <option key={acc.id} value={acc.id}>
                    {acc.accountType} ({maskAccountNumber(acc.accountNumber)}) — {formatINR(acc.balance)}
                  </option>
                ))}
              </select>
              <div className="flex justify-end">
                <Button
                  disabled={!selectedSource}
                  onClick={() => {
                    if (!fromAccountId && selectedSource) setFromAccountId(selectedSource.id);
                    setStep(2);
                  }}
                >
                  Next <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}

          {step === 2 && (
            <div className="space-y-4">
              <div>
                <label htmlFor="beneficiaryName" className="mb-1.5 block text-sm font-medium">
                  Beneficiary Name
                </label>
                <Input
                  id="beneficiaryName"
                  placeholder="Priya Verma"
                  value={beneficiaryName}
                  onChange={(e) => setBeneficiaryName(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="toAccountNumber" className="mb-1.5 block text-sm font-medium">
                  Beneficiary Account Number
                </label>
                <Input
                  id="toAccountNumber"
                  placeholder="ACC10002345"
                  value={toAccountNumber}
                  onChange={(e) => setToAccountNumber(e.target.value)}
                />
              </div>
              <div className="flex justify-between">
                <Button variant="outline" onClick={() => setStep(1)}>
                  <ArrowLeft className="h-4 w-4" /> Back
                </Button>
                <Button
                  onClick={() => {
                    if (!beneficiaryName.trim() || !toAccountNumber.trim()) {
                      setValidationError('Enter both beneficiary name and account number.');
                      return;
                    }
                    setValidationError(null);
                    setStep(3);
                  }}
                >
                  Next <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-4">
              <div>
                <label htmlFor="transferAmount" className="mb-1.5 block text-sm font-medium">
                  Amount (INR)
                </label>
                <Input
                  id="transferAmount"
                  type="number"
                  min="1"
                  placeholder="2500"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="transferDesc" className="mb-1.5 block text-sm font-medium">
                  Description (Optional)
                </label>
                <Input
                  id="transferDesc"
                  placeholder="Rent / Invoice payment"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>
              <div className="flex justify-between">
                <Button variant="outline" onClick={() => setStep(2)}>
                  <ArrowLeft className="h-4 w-4" /> Back
                </Button>
                <Button onClick={validateAmountAndProceed}>
                  Review <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}

          {step === 4 && (
            <div className="space-y-4">
              <dl className="space-y-2 rounded-lg border p-4 text-sm">
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">From</dt>
                  <dd className="font-mono">
                    {selectedSource?.accountType} ({maskAccountNumber(selectedSource?.accountNumber)})
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Beneficiary</dt>
                  <dd>{beneficiaryName}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">To Account</dt>
                  <dd className="font-mono">{toAccountNumber}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Amount</dt>
                  <dd className="font-bold">{formatINR(Number(amount))}</dd>
                </div>
              </dl>
              <div className="flex justify-between">
                <Button variant="outline" onClick={() => setStep(3)}>
                  <ArrowLeft className="h-4 w-4" /> Edit
                </Button>
                <Button onClick={() => setStep(5)}>
                  Proceed to Confirm <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}

          {step === 5 && (
            <div className="space-y-4">
              <div className="flex items-start gap-3 rounded-lg border bg-muted/40 p-4 text-sm">
                <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-accent" />
                <p>
                  You are authorizing a transfer of <strong>{formatINR(Number(amount))}</strong> to{' '}
                  <strong>{beneficiaryName}</strong> ({toAccountNumber}).
                </p>
              </div>
              <label className="flex items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  checked={confirmed}
                  onChange={(e) => setConfirmed(e.target.checked)}
                />
                I confirm the recipient and amount are accurate.
              </label>
              <div className="flex justify-between">
                <Button variant="outline" onClick={() => setStep(4)}>
                  <ArrowLeft className="h-4 w-4" /> Back
                </Button>
                <Button
                  variant="accent"
                  disabled={!confirmed || transferMutation.isPending}
                  onClick={() => transferMutation.mutate()}
                >
                  {transferMutation.isPending ? 'Submitting...' : 'Confirm & Send'}
                </Button>
              </div>
            </div>
          )}

          {step === 6 && receipt && (
            <div className="space-y-4">
              <div className="flex items-center gap-2 text-emerald-600 dark:text-emerald-400">
                <CheckCircle2 className="h-6 w-6" />
                <span className="text-lg font-semibold">Transfer {receipt.status}</span>
              </div>
              <dl className="space-y-2 rounded-lg border p-4 text-sm">
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Transaction ID</dt>
                  <dd className="font-mono">#{receipt.id}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Amount</dt>
                  <dd className="font-bold">{formatINR(receipt.amount)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-muted-foreground">Date</dt>
                  <dd>{formatDateTime(receipt.createdAt)}</dd>
                </div>
              </dl>
              <Button
                variant="outline"
                onClick={() => {
                  setStep(1);
                  setConfirmed(false);
                  setAmount('');
                  setReceipt(null);
                }}
              >
                New Transfer
              </Button>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
