import api from './api';
import type { ApiResponse, LoginVO } from '../types/common';

export const authApi = {
  login: (data: { username: string; password: string }) =>
    api.post<any, ApiResponse<LoginVO>>('/auth/login', data),
  register: (data: { username: string; password: string; nickname: string; email: string; role?: string }) =>
    api.post<any, ApiResponse<LoginVO>>('/auth/register', data),
  me: () => api.get<any, ApiResponse<any>>('/auth/me'),
  forgotPassword: (email: string) =>
    api.post<any, ApiResponse<null>>('/auth/forgot-password', { email }),
  validateResetToken: (token: string, csrfToken: string) =>
    api.post<any, ApiResponse<null>>('/auth/validate-reset-token', { token, csrfToken }),
  resetPassword: (data: { token: string; csrfToken: string; newPassword: string }) =>
    api.post<any, ApiResponse<null>>('/auth/reset-password', data),
};
