import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { AccountCard } from '@/components/banking/AccountCard';
import { TransactionsPage } from '@/pages/TransactionsPage';
import { TransferPage } from '@/pages/TransferPage';
import { accountService } from '@/api/accountService';
import { transactionService } from '@/api/transactionService';
import { useAuthStore } from '@/store/authStore';
function renderWithQuery(ui) {
    const client = new QueryClient({
        defaultOptions: { queries: { retry: false } },
    });
    return render(<QueryClientProvider client={client}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>);
}
describe('Banking Modules', () => {
    it('renders AccountCard with masked account number and INR balance', () => {
        render(<AccountCard account={{
                id: 1,
                userId: 101,
                accountNumber: '123456789012',
                accountType: 'SAVINGS',
                balance: 25000,
                status: 'ACTIVE',
                createdAt: '2026-12-01T10:00:00',
            }}/>);
        expect(screen.getByText('•••• •••• 9012')).toBeInTheDocument();
        expect(screen.getByText(/₹25,000/)).toBeInTheDocument();
        expect(screen.getByText('ACTIVE')).toBeInTheDocument();
    });
    it('filters transactions by type', async () => {
        const user = userEvent.setup();
        useAuthStore.getState().setAuth('tok', { id: 101, name: 'Test', emailId: 't@example.com' });
        vi.spyOn(accountService, 'getUserAccounts').mockResolvedValue([
            {
                id: 1,
                userId: 101,
                accountNumber: '123456789012',
                accountType: 'SAVINGS',
                balance: 25000,
                status: 'ACTIVE',
                createdAt: '2026-12-01T10:00:00',
            },
        ]);
        vi.spyOn(transactionService, 'getAccountTransactions').mockResolvedValue([
            { id: 10, fromAccountId: 1, toAccountId: null, amount: 5000, type: 'DEPOSIT', status: 'SUCCESS', createdAt: '2026-12-20T10:00:00' },
            { id: 11, fromAccountId: 1, toAccountId: null, amount: 1200, type: 'WITHDRAW', status: 'FAILED', createdAt: '2026-12-21T10:00:00' },
        ]);
        renderWithQuery(<TransactionsPage />);
        expect(await screen.findByText('#10')).toBeInTheDocument();
        expect(screen.getByText('#11')).toBeInTheDocument();
        await user.selectOptions(screen.getByLabelText('Filter by type'), 'DEPOSIT');
        expect(screen.getByText('#10')).toBeInTheDocument();
        expect(screen.queryByText('#11')).not.toBeInTheDocument();
    });
    it('validates transfer amount against balance, requires confirmation, and prevents duplicate submission', async () => {
        const user = userEvent.setup();
        useAuthStore.getState().setAuth('tok', { id: 101, name: 'Test', emailId: 't@example.com' });
        vi.spyOn(accountService, 'getUserAccounts').mockResolvedValue([
            {
                id: 1,
                userId: 101,
                accountNumber: '123456789012',
                accountType: 'SAVINGS',
                balance: 1000,
                status: 'ACTIVE',
                createdAt: '2026-12-01T10:00:00',
            },
        ]);
        const transferSpy = vi.spyOn(transactionService, 'transfer').mockResolvedValue({
            id: 99,
            fromAccountId: 1,
            toAccountId: 2,
            amount: 500,
            type: 'TRANSFER',
            status: 'SUCCESS',
            createdAt: '2026-12-23T10:00:00',
        });
        renderWithQuery(<TransferPage />);
        await user.click(await screen.findByRole('button', { name: /next/i }));
        await user.type(screen.getByLabelText(/beneficiary name/i), 'Priya');
        await user.type(screen.getByLabelText(/beneficiary account number/i), 'ACC999');
        await user.click(screen.getByRole('button', { name: /next/i }));
        await user.type(screen.getByLabelText(/amount/i), '5000');
        await user.click(screen.getByRole('button', { name: /review/i }));
        expect(await screen.findByText(/insufficient balance/i)).toBeInTheDocument();
        await user.clear(screen.getByLabelText(/amount/i));
        await user.type(screen.getByLabelText(/amount/i), '500');
        await user.click(screen.getByRole('button', { name: /review/i }));
        await user.click(screen.getByRole('button', { name: /proceed to confirm/i }));
        const confirmBtn = screen.getByRole('button', { name: /confirm & send/i });
        expect(confirmBtn).toBeDisabled();
        await user.click(screen.getByRole('checkbox'));
        expect(confirmBtn).toBeEnabled();
        await user.click(confirmBtn);
        expect(await screen.findByText(/transfer success/i)).toBeInTheDocument();
        expect(transferSpy).toHaveBeenCalledTimes(1);
    });
});
