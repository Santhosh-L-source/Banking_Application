import { apiClient } from '@/api/client';
export const authService = {
    async login(payload) {
        const { data } = await apiClient.post('/api/login', payload);
        return data;
    },
    async register(payload) {
        const { data } = await apiClient.post('/api/signup', payload);
        return data;
    },
    async forgotPassword(payload) {
        const { data } = await apiClient.post('/api/forgot-password', payload);
        return data;
    },
    async resetPassword(payload) {
        const { data } = await apiClient.post('/api/reset-password', payload);
        return data;
    },
    async getCurrentUser() {
        const { data } = await apiClient.get('/api/me');
        return data;
    },
    async refreshToken() {
        const { data } = await apiClient.post('/api/refresh');
        return data;
    },
    async updateProfile(userId, payload) {
        const { data } = await apiClient.put(`/api/users/${userId}`, payload);
        return data;
    },
};
