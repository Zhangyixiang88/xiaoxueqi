import { createContext, useContext, useState, useCallback, type ReactNode } from 'react';

interface Toast { id: number; type: 'ok' | 'err'; msg: string; }

const Ctx = createContext<{ toast: (type: 'ok' | 'err', msg: string) => void }>(null!);
export const useToast = () => useContext(Ctx);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  let _id = 0;

  const toast = useCallback((type: 'ok' | 'err', msg: string) => {
    const id = ++_id;
    setToasts((p) => [...p, { id, type, msg }]);
    setTimeout(() => setToasts((p) => p.filter((t) => t.id !== id)), 2800);
  }, []);

  return (
    <Ctx.Provider value={{ toast }}>
      {children}
      <div className="toast-container">
        {toasts.map((t) => (
          <div key={t.id} className={`toast ${t.type}`}>
            <span style={{ color: t.type === 'ok' ? 'var(--ok)' : 'var(--red)', fontWeight: 700 }}>
              {t.type === 'ok' ? '✓' : '✕'}
            </span> {t.msg}
          </div>
        ))}
      </div>
    </Ctx.Provider>
  );
}
