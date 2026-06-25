import api from './api';
import type { ApiResponse, PageResponse, AuditLogVO } from '../types/common';

export const adminApi = {
  // Review queue
  reviewQueue: (params?: { type?: string; status?: string; page?: number }) =>
    api.get<any, ApiResponse<PageResponse<any>>>('/admin/review-queue', { params }),

  claim: (id: number) => api.put<any, ApiResponse<any>>(`/admin/resources/${id}/claim`),

  approve: (id: number) => api.put<any, ApiResponse<any>>(`/admin/resources/${id}/approve`),

  reject: (id: number, reason: string) => api.put<any, ApiResponse<any>>(`/admin/resources/${id}/reject`, { reason }),

  publish: (id: number) => api.put<any, ApiResponse<any>>(`/admin/resources/${id}/publish`),

  adminDelete: (id: number, reason?: string) => api.delete<any, ApiResponse<null>>(`/admin/resources/${id}`, { data: { reason } }),

  // Audit logs
  auditLogs: (params?: { userId?: number; action?: string; targetType?: string; page?: number }) =>
    api.get<any, ApiResponse<PageResponse<AuditLogVO>>>('/admin/audit/logs', { params }),

  // Roles
  setRole: (id: number, role: string) => api.put<any, ApiResponse<any>>(`/admin/users/${id}/role`, { role }),

  // Competition management
  createCompetition: (data: any) => api.post<any, ApiResponse<any>>('/admin/competition', data),
  publishCompetition: (id: number) => api.put<any, ApiResponse<any>>(`/admin/competition/${id}/publish`),
  closeCompetition: (id: number) => api.put<any, ApiResponse<any>>(`/admin/competition/${id}/close`),
  assignJudges: (id: number, judgeIds: number[]) => api.post<any, ApiResponse<null>>(`/admin/competition/${id}/judges`, { judgeIds }),
  startLottery: (id: number) => api.put<any, ApiResponse<null>>(`/admin/competition/${id}/start-lottery`),
  startReview: (id: number) => api.put<any, ApiResponse<null>>(`/admin/competition/${id}/start-review`),
  completeReview: (id: number) => api.put<any, ApiResponse<null>>(`/admin/competition/${id}/complete-review`),
};
