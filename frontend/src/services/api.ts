import axios, { type AxiosInstance } from 'axios';

const api: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (r) => r.data,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      if (!window.location.pathname.includes('/login')) window.location.href = '/login';
    }
    return Promise.reject(err.response?.data || err);
  }
);

export default api;
export function setToken(token: string) { localStorage.setItem('token', token); }
export function setUserInfo(user: unknown) { localStorage.setItem('user', JSON.stringify(user)); }
export function getUserInfo() { try { const u = localStorage.getItem('user'); return u ? JSON.parse(u) : null; } catch { return null; } }
export function logout() { localStorage.removeItem('token'); localStorage.removeItem('user'); }
export function isLoggedIn() { return !!localStorage.getItem('token'); }
