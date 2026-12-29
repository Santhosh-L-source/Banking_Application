import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { AssistantPage } from '@/pages/AssistantPage';
import { accountService } from '@/api/accountService';
import { agentService } from '@/api/agentService';
import { apiClient } from '@/api/client';
import { useAuthStore } from '@/store/authStore';
function renderAssistant() {
    const client = new QueryClient({
        defaultOptions: { queries: { retry: false } },
    });
    return render(<QueryClientProvider client={client}>
      <MemoryRouter>
        <AssistantPage />
      </MemoryRouter>
    </QueryClientProvider>);
}
describe('AI Assistant & API Error Handling', () => {
    it('displays backend-provided agentsUsed badges and timeline', async () => {
        const user = userEvent.setup();
        vi.spyOn(accountService, 'getUserAccounts').mockResolvedValue([]);
        vi.spyOn(agentService, 'chat').mockResolvedValue({
            response: 'Your balance is ₹25,000.',
            agentsUsed: ['ACCOUNT'],
        });
        renderAssistant();
        await user.click(screen.getByRole('button', { name: 'What is my account balance?' }));
        expect(await screen.findByText('Your balance is ₹25,000.')).toBeInTheDocument();
        expect(screen.getByText('ACCOUNT AGENT')).toBeInTheDocument();
        expect(screen.getByText(/Supervisor Agent — Request understood/)).toBeInTheDocument();
    });
    it('shows retry button when AI Assistant fails', async () => {
        const user = userEvent.setup();
        vi.spyOn(accountService, 'getUserAccounts').mockResolvedValue([]);
        vi.spyOn(agentService, 'chat').mockRejectedValue({ status: 502, message: 'Gateway timeout' });
        renderAssistant();
        await user.click(screen.getByRole('button', { name: 'What is my account balance?' }));
        expect(await screen.findByText('Gateway timeout')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: /retry/i })).toBeInTheDocument();
    });
    it('marks session expired on 401 API response', async () => {
        useAuthStore.getState().setAuth('expired-token', {
            id: 1,
            name: 'User',
            emailId: 'u@example.com',
        });
        const adapter = apiClient.defaults.adapter;
        apiClient.defaults.adapter = async (config) => {
            throw {
                isAxiosError: true,
                config,
                response: { status: 401, data: { message: 'Unauthorized' } },
                message: 'Request failed with status code 401',
            };
        };
        await expect(apiClient.get('/api/me')).rejects.toMatchObject({ status: 401 });
        expect(useAuthStore.getState().sessionExpired).toBe(true);
        expect(useAuthStore.getState().token).toBeNull();
        apiClient.defaults.adapter = adapter;
    });
});
