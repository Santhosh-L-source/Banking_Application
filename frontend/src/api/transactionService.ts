import { apiClient } from '@/api/client';
import type { BankTransaction } from '@/types/banking';

export interface TransferPayload {
  fromAccountId: number;
  toAccountId?: number;
  toAccountNumber?: string;
  amount: number;
}

export const transactionService = {
  async getAccountTransactions(accountId: number): Promise<BankTransaction[]> {
    const { data } = await apiClient.get<BankTransaction[]>(
      `/transactions/account/${accountId}`
    );
    return data;
  },

  async getTransaction(transactionId: number): Promise<BankTransaction> {
    const { data } = await apiClient.get<BankTransaction>(
      `/transactions/${transactionId}`
    );
    return data;
  },

  async deposit(accountId: number, amount: number): Promise<BankTransaction> {
    const { data } = await apiClient.post<BankTransaction>('/transactions/deposit', {
      accountId,
      amount,
    });
    return data;
  },

  async withdraw(accountId: number, amount: number): Promise<BankTransaction> {
    const { data } = await apiClient.post<BankTransaction>('/transactions/withdraw', {
      accountId,
      amount,
    });
    return data;
  },

  /**
   * Sends X-Idempotency-Key header for duplicate-submission protection;
   * backend TransferRequest accepts { fromAccountId, toAccountId, toAccountNumber, amount }.
   */
  async transfer(
    payload: TransferPayload,
    idempotencyKey: string
  ): Promise<BankTransaction> {
    const { data } = await apiClient.post<BankTransaction>(
      '/transactions/transfer',
      payload,
      {
        headers: {
          'X-Idempotency-Key': idempotencyKey,
        },
      }
    );
    return data;
  },

  async downloadEStatement(accountId: number): Promise<string> {
    const { data } = await apiClient.get<string>(
      `/transactions/account/${accountId}/estatement`
    );
    return data;
  },
};
