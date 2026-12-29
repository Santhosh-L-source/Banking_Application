import { useQuery } from '@tanstack/react-query';
import { accountService } from '@/api/accountService';
import { transactionService } from '@/api/transactionService';
import { useAuthStore } from '@/store/authStore';
export function useUserAccounts() {
    const userId = useAuthStore((s) => s.user?.id);
    return useQuery({
        queryKey: ['accounts', userId],
        queryFn: () => accountService.getUserAccounts(userId),
        enabled: Boolean(userId),
    });
}
export function useAccountTransactions(accountId) {
    return useQuery({
        queryKey: ['transactions', accountId],
        queryFn: () => transactionService.getAccountTransactions(accountId),
        enabled: Boolean(accountId),
    });
}
export function computeMonthlyMetrics(accounts, transactions) {
    const totalBalance = accounts.reduce((sum, a) => sum + (a.balance || 0), 0);
    const activeAccounts = accounts.filter((a) => a.status === 'ACTIVE').length;
    const now = new Date();
    const currentMonth = now.getMonth();
    const currentYear = now.getFullYear();
    let monthlyIncome = 0;
    let monthlyExpenses = 0;
    for (const tx of transactions) {
        if (tx.status !== 'SUCCESS')
            continue;
        const d = new Date(tx.createdAt);
        if (d.getMonth() !== currentMonth || d.getFullYear() !== currentYear)
            continue;
        if (tx.type === 'DEPOSIT') {
            monthlyIncome += tx.amount;
        }
        else if (tx.type === 'WITHDRAW' || tx.type === 'TRANSFER') {
            monthlyExpenses += tx.amount;
        }
    }
    const totalSavings = accounts
        .filter((a) => a.accountType === 'SAVINGS')
        .reduce((sum, a) => sum + (a.balance || 0), 0);
    return {
        totalBalance,
        activeAccounts,
        monthlyIncome,
        monthlyExpenses,
        totalSavings,
    };
}
export function deriveFraudAlerts(transactions) {
    const alerts = [];
    const HIGH_VALUE_THRESHOLD = 50000;
    for (const tx of transactions) {
        if (tx.amount > HIGH_VALUE_THRESHOLD) {
            alerts.push({
                id: `high-${tx.id}`,
                transactionId: tx.id,
                severity: 'HIGH',
                title: 'High-Value Transaction',
                description: `Transaction #${tx.id} (${tx.type}) exceeded ₹50,000 threshold.`,
                amount: tx.amount,
                timestamp: tx.createdAt,
            });
        }
        else if (tx.status === 'FAILED') {
            alerts.push({
                id: `failed-${tx.id}`,
                transactionId: tx.id,
                severity: 'MEDIUM',
                title: 'Failed Transaction Attempt',
                description: `Transaction #${tx.id} (${tx.type}) failed to complete.`,
                amount: tx.amount,
                timestamp: tx.createdAt,
            });
        }
    }
    return alerts;
}
