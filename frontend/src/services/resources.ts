import api from './api';
import type { ApiResponse, PageResponse, ResourceVO, ResourceDetailVO } from '../types/common';

function uploadXHR(path: string, fd: FormData, onProgress?: (p: number) => void): Promise<any> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', `/api${path}`);
    const token = localStorage.getItem('token');
    if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`);
    xhr.upload.onprogress = (e) => { if (e.lengthComputable && onProgress) onProgress(Math.round(e.loaded * 100 / e.total)); };
    xhr.onload = () => {
      if (xhr.status === 401) { localStorage.clear(); window.location.href = '/login'; reject(new Error('登录过期')); return; }
      try { const d = JSON.parse(xhr.responseText); resolve(d); } catch { reject(new Error('解析失败')); }
    };
    xhr.onerror = () => reject(new Error('网络错误'));
    xhr.send(fd);
  });
}

export const resourceApi = {
  list: (params?: { status?: string; categoryId?: number; tagId?: number; page?: number; size?: number }) =>
    api.get<any, ApiResponse<PageResponse<ResourceVO>>>('/resources', { params }),

  detail: (id: number) => api.get<any, ApiResponse<ResourceDetailVO>>(`/resources/${id}`),

  myList: (page?: number) => api.get<any, ApiResponse<PageResponse<ResourceVO>>>('/resources/my', { params: { page, size: 20 } }),

  upload: (fd: FormData, onProgress?: (p: number) => void) => uploadXHR('/resources/upload', fd, onProgress),

  update: (id: number, data: { title?: string; description?: string }) =>
    api.put<any, ApiResponse<ResourceVO>>(`/resources/${id}`, data),

  submit: (id: number) => api.post<any, ApiResponse<null>>(`/resources/${id}/submit`),
  resubmit: (id: number, data: { title?: string; description?: string }) =>
    api.post<any, ApiResponse<null>>(`/resources/${id}/resubmit`, data),

  publish: (id: number) => api.post<any, ApiResponse<ResourceVO>>(`/resources/${id}/publish`),
  delete: (id: number) => api.delete<any, ApiResponse<null>>(`/resources/${id}`),

  preview: (id: number) => api.get<any, ApiResponse<{ previewUrl: string }>>(`/resources/${id}/preview`),
  download: (id: number) => api.get<any, ApiResponse<ResourceVO>>(`/resources/${id}/download`),
};
