import api from './api';
import type { ApiResponse } from '../types/common';

export const userApi = {
  profile: () => api.get<any, ApiResponse<any>>('/user/profile'),
  updateNickname: (nickname: string) => api.put<any, ApiResponse<any>>('/user/nickname', { nickname }),
  uploadAvatar: (fd: FormData) => api.post<any, ApiResponse<any>>('/user/avatar', fd),
};
