import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import { authApi } from '@/services/auth';
import { setToken, setUserInfo, getUserInfo, logout as clearAuth, isLoggedIn } from '@/services/api';
import type { UserVO } from '@/types/common';

interface AuthCtx {
  user: UserVO | null; loading: boolean;
  login: (u: string, p: string) => Promise<void>;
  register: (d: { username: string; password: string; nickname: string; email: string; role?: string }) => Promise<void>;
  logout: () => void; refresh: () => Promise<void>;
}

const Ctx = createContext<AuthCtx>(null!);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserVO | null>(getUserInfo());
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    if (!isLoggedIn()) { setLoading(false); return; }
    try { const r = await authApi.me(); setUser(r.data); setUserInfo(r.data); } catch { clearAuth(); setUser(null); }
    finally { setLoading(false); }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const login = useCallback(async (username: string, password: string) => {
    const r = await authApi.login({ username, password });
    setToken(r.data.token); setUserInfo(r.data.user); setUser(r.data.user);
  }, []);

  const register = useCallback(async (d: { username: string; password: string; nickname: string; email: string; role?: string }) => {
    const r = await authApi.register(d);
    setToken(r.data.token); setUserInfo(r.data.user); setUser(r.data.user);
  }, []);

  const logout = useCallback(() => { clearAuth(); setUser(null); }, []);

  return <Ctx.Provider value={{ user, loading, login, register, logout, refresh }}>{children}</Ctx.Provider>;
}
