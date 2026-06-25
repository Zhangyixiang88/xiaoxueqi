import api from './api';
import type { ApiResponse } from '../types/common';

export const likeApi = {
  toggle: (targetId: number, targetType: string) =>
    api.post<any, ApiResponse<{ liked: boolean; count: number }>>('/likes/toggle', { targetId, targetType }),
  status: (targetId: number, targetType: string) =>
    api.get<any, ApiResponse<{ liked: boolean }>>('/likes/status', { params: { targetId, targetType } }),
};
