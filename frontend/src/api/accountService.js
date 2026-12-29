import { apiClient } from '@/api/client';
export const accountService = {
    async getUserAccounts(userId) {
        const { data } = await apiClient.get(`/accounts/user/${userId}/all`);
        return data;
    },
    async getAccount(accountId) {
        const { data } = await apiClient.get(`/accounts/${accountId}`);
        return data;
    },
    async getAccountByNumber(accountNumber) {
        const { data } = await apiClient.get(`/accounts/number/${encodeURIComponent(accountNumber)}`);
        return data;
    },
    async createAccount(userId, accountType) {
        const { data } = await apiClient.post('/accounts', {
            userId,
            accountType,
        });
        return data;
    },
    async blockAccount(accountId) {
        const { data } = await apiClient.put(`/accounts/${accountId}/block`);
        return data;
    },
    async unblockAccount(accountId) {
        const { data } = await apiClient.put(`/accounts/${accountId}/unblock`);
        return data;
    },
};
