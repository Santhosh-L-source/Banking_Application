import { apiClient } from '@/api/client';
export const transactionService = {
    async getAccountTransactions(accountId) {
        const { data } = await apiClient.get(`/transactions/account/${accountId}`);
        return data;
    },
    async getTransaction(transactionId) {
        const { data } = await apiClient.get(`/transactions/${transactionId}`);
        return data;
    },
    async deposit(accountId, amount) {
        const { data } = await apiClient.post('/transactions/deposit', {
            accountId,
            amount,
        });
        return data;
    },
    async withdraw(accountId, amount) {
        const { data } = await apiClient.post('/transactions/withdraw', {
            accountId,
            amount,
        });
        return data;
    },
    /**
     * Sends X-Idempotency-Key header for duplicate-submission protection;
     * backend TransferRequest accepts { fromAccountId, toAccountId, toAccountNumber, amount }.
     */
    async transfer(payload, idempotencyKey) {
        const { data } = await apiClient.post('/transactions/transfer', payload, {
            headers: {
                'X-Idempotency-Key': idempotencyKey,
            },
        });
        return data;
    },
    async downloadEStatement(accountId) {
        const { data } = await apiClient.get(`/transactions/account/${accountId}/estatement`);
        return data;
    },
};
