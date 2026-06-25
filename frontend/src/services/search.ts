import api from './api';
import type { ApiResponse, CategoryVO, TagVO } from '../types/common';

export const commonApi = {
  search: (params?: { keyword?: string; type?: string; fileType?: string; page?: number; size?: number }) =>
    api.get<any, ApiResponse<any>>('/search', { params }),
  categories: () => api.get<any, ApiResponse<CategoryVO[]>>('/categories'),
  tags: (categoryId?: number) => api.get<any, ApiResponse<TagVO[]>>('/tags', { params: categoryId ? { categoryId } : {} }),
};
