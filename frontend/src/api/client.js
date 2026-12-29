import axios from 'axios';
import { useAuthStore } from '@/store/authStore';
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';
export const apiClient = axios.create({
    baseURL: API_BASE_URL,
    timeout: 15000,
    headers: {
        'Content-Type': 'application/json',
    },
});
apiClient.interceptors.request.use((config) => {
    const token = useAuthStore.getState().token;
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});
apiClient.interceptors.response.use((response) => response, (error) => {
    const status = error.response?.status ?? 0;
    if (status === 401) {
        const hasToken = Boolean(useAuthStore.getState().token);
        if (hasToken) {
            useAuthStore.getState().markSessionExpired();
        }
    }
    const data = error.response?.data;
    let message = error.message || 'Unexpected network error';
    if (typeof data === 'string' && data.trim()) {
        message = data;
    }
    else if (data && typeof data === 'object') {
        message = data.message || data.error || message;
    }
    return Promise.reject({ status, message });
});
