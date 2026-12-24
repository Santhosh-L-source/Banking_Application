import { apiClient } from '@/api/client';
import type { AccountType, BankAccount } from '@/types/banking';

export const accountService = {
  async getUserAccounts(userId: number): Promise<BankAccount[]> {
    const { data } = await apiClient.get<BankAccount[]>(`/accounts/user/${userId}/all`);
    return data;
  },

  async getAccount(accountId: number): Promise<BankAccount> {
    const { data } = await apiClient.get<BankAccount>(`/accounts/${accountId}`);
    return data;
  },

  async getAccountByNumber(accountNumber: string): Promise<BankAccount> {
    const { data } = await apiClient.get<BankAccount>(
      `/accounts/number/${encodeURIComponent(accountNumber)}`
    );
    return data;
  },

  async createAccount(userId: number, accountType: AccountType): Promise<BankAccount> {
    const { data } = await apiClient.post<BankAccount>('/accounts', {
      userId,
      accountType,
    });
    return data;
  },

  async blockAccount(accountId: number): Promise<BankAccount> {
    const { data } = await apiClient.put<BankAccount>(`/accounts/${accountId}/block`);
    return data;
  },

  async unblockAccount(accountId: number): Promise<BankAccount> {
    const { data } = await apiClient.put<BankAccount>(`/accounts/${accountId}/unblock`);
    return data;
  },
};
