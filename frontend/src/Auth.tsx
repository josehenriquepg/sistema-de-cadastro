import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { api, hasToken, json, setToken } from './api';
import type { Token, Usuario } from './types';
import { Erro, Loading } from './components/ui';

interface AuthState {
  user?: Usuario; notice: string; login(email: string, senha: string): Promise<void>;
  logout(): Promise<void>; clear(message?: string): void;
}
const Context = createContext<AuthState | null>(null);
export const useAuth = () => {
  const value = useContext(Context);
  if (!value) throw new Error('AuthProvider ausente');
  return value;
};
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Usuario>();
  const [loading, setLoading] = useState(hasToken());
  const [error, setError] = useState<unknown>();
  const [attempt, setAttempt] = useState(0);
  const [notice, setNotice] = useState('');
  const clear = useCallback((message = '') => { setToken(null); setUser(undefined); setNotice(message); setError(undefined); }, []);
  useEffect(() => {
    const expired = () => clear('Sua sessão expirou. Entre novamente.');
    window.addEventListener('petshop:expired', expired);
    return () => window.removeEventListener('petshop:expired', expired);
  }, [clear]);
  useEffect(() => {
    const controller = new AbortController();
    if (hasToken()) {
      setLoading(true); setError(undefined);
      api<Usuario>('/autenticacao/me', { signal: controller.signal })
        .then(u => { if (!controller.signal.aborted) setUser(u); })
        .catch(e => { if (!controller.signal.aborted && hasToken()) setError(e); })
        .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    } else setLoading(false);
    return () => controller.abort();
  }, [attempt]);
  async function login(email: string, senha: string) {
    const result = await api<Token>('/autenticacao/login', json('POST', { email, senha }));
    setToken(result.token);
    try { setUser(await api<Usuario>('/autenticacao/me')); setNotice(''); }
    catch (e) { setToken(null); throw e; }
  }
  async function logout() { await api('/autenticacao/sair', json('POST')); clear('Você saiu com segurança.'); }
  if (loading) return <div className="full-state"><Loading /></div>;
  if (error) return <div className="full-state"><div className="panel max-w-lg"><Erro error={error} /><button className="primary" onClick={() => setAttempt(n => n + 1)}>Tentar novamente</button><button onClick={() => clear()}>Voltar ao login</button></div></div>;
  return <Context.Provider value={{ user, login, logout, clear, notice }}>{children}</Context.Provider>;
}
export function Protected({ admin = false }: { admin?: boolean }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  if (admin && user.perfil !== 'ADMIN') return <Navigate to="/" replace />;
  return <Outlet />;
}
