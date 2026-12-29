import type { Problem } from './types';

const BASE = (import.meta.env.VITE_API_URL || '/api/v1').replace(/\/$/, '');
const KEY = 'petshop.token';
let token = sessionStorage.getItem(KEY);
export function setToken(value: string | null) {
  token = value;
  if (value) sessionStorage.setItem(KEY, value); else sessionStorage.removeItem(KEY);
}
export const hasToken = () => !!token;
export class ApiError extends Error {
  constructor(public status: number, public problem: Problem) {
    super(problem.detail || problem.title || 'Não foi possível concluir a operação.');
  }
}
export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers);
  headers.set('Accept', 'application/json');
  if (options.body) headers.set('Content-Type', 'application/json');
  const usedToken = token;
  if (usedToken && path !== '/autenticacao/login') headers.set('Authorization', 'Bearer ' + usedToken);
  let response: Response;
  try {
    response = await fetch(BASE + path, { ...options, headers, credentials: 'omit', cache: 'no-store' });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiError(0, { detail: 'Não foi possível conectar ao servidor. Confira sua conexão e tente novamente.' });
  }
  if (response.status === 401 && path !== '/autenticacao/login' && token === usedToken) {
    setToken(null);
    window.dispatchEvent(new Event('petshop:expired'));
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({ detail: 'O servidor não respondeu como esperado.' }));
    throw new ApiError(response.status, problem);
  }
  return response.status === 204 ? undefined as T : response.json();
}
export const json = (method: string, data?: unknown): RequestInit => ({
  method, ...(data === undefined ? {} : { body: JSON.stringify(data) }),
});
export function query(values: Record<string, string | number | undefined | null>) {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => { if (value !== undefined && value !== null && value !== '') params.set(key, String(value)); });
  return params.toString();
}
