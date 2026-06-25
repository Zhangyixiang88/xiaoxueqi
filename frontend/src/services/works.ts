import api from './api';
import type { ApiResponse, PageResponse, WorkVO, WorkDetailVO } from '../types/common';

export const workApi = {
  list: (params?: { status?: string; categoryId?: number; workType?: string; page?: number; size?: number }) =>
    api.get<any, ApiResponse<PageResponse<WorkVO>>>('/works', { params }),

  detail: (id: number) => api.get<any, ApiResponse<WorkDetailVO>>(`/works/${id}`),

  create: (fd: FormData) => api.post<any, ApiResponse<WorkVO>>('/works/create', fd),

  submit: (id: number) => api.post<any, ApiResponse<null>>(`/works/${id}/submit`),

  delete: (id: number) => api.delete<any, ApiResponse<null>>(`/works/${id}`),

  myList: (page?: number) => api.get<any, ApiResponse<PageResponse<WorkVO>>>('/works/my', { params: { page, size: 20 } }),
};
