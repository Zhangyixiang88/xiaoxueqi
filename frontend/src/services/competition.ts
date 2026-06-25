import api from './api';
import type { ApiResponse, PageResponse, CompetitionVO } from '../types/common';

export const competitionApi = {
  list: (params?: { status?: string; page?: number; size?: number }) =>
    api.get<any, ApiResponse<PageResponse<CompetitionVO>>>('/competition', { params }),

  detail: (id: number) => api.get<any, ApiResponse<CompetitionVO>>(`/competition/${id}`),

  submit: (id: number, data: { projectName: string; videoUrl: string; teamName: string; teamMembers: { name: string; studentId: string }[]; description: string }) =>
    api.post<any, ApiResponse<any>>(`/competition/${id}/submit`, data),

  lottery: (id: number) => api.post<any, ApiResponse<{ submissionId: number; lotteryNumber: number }>>(`/competition/${id}/lottery`),

  myLottery: (id: number) => api.get<any, ApiResponse<{ lotteryNumber: number }>>(`/competition/${id}/lottery/my`),

  results: (id: number) => api.get<any, ApiResponse<any[]>>(`/competition/${id}/results`),
};
