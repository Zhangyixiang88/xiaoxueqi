import api from './api';
import type { ApiResponse, PageResponse, CommentVO } from '../types/common';

export const commentApi = {
  list: (params: { targetId: number; targetType: string; page?: number; size?: number }) =>
    api.get<any, ApiResponse<PageResponse<CommentVO>>>('/comments', { params }),
  create: (data: { targetId: number; targetType: string; content: string; parentId?: number }) =>
    api.post<any, ApiResponse<CommentVO>>('/comments', data),
  delete: (id: number) => api.delete<any, ApiResponse<null>>(`/comments/${id}`),
};
