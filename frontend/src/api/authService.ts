import { apiClient } from '@/api/client';
import type { AuthResponse, User } from '@/types/banking';
import type {
  ForgotPasswordFormValues,
  LoginFormValues,
  ProfileFormValues,
  RegisterFormValues,
  ResetPasswordFormValues,
} from '@/schemas/bankingSchemas';

export const authService = {
  async login(payload: LoginFormValues): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/api/login', payload);
    return data;
  },

  async register(payload: RegisterFormValues): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/api/signup', payload);
    return data;
  },

  async forgotPassword(payload: ForgotPasswordFormValues): Promise<string> {
    const { data } = await apiClient.post<string>('/api/forgot-password', payload);
    return data;
  },

  async resetPassword(payload: ResetPasswordFormValues): Promise<string> {
    const { data } = await apiClient.post<string>('/api/reset-password', payload);
    return data;
  },

  async getCurrentUser(): Promise<User> {
    const { data } = await apiClient.get<User>('/api/me');
    return data;
  },

  async refreshToken(): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/api/refresh');
    return data;
  },

  async updateProfile(userId: number, payload: ProfileFormValues): Promise<User> {
    const { data } = await apiClient.put<User>(`/api/users/${userId}`, payload);
    return data;
  },
};
