import axios, { AxiosError } from 'axios';
import type { Page } from './types';

export const TOKEN_KEY = 'fp_token';
export const REFRESH_KEY = 'fp_refresh';
export const USER_KEY = 'fp_user';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 20000
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const url = error.config?.url || '';
    if (error.response?.status === 401 && !url.includes('/auth/login')) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(REFRESH_KEY);
      localStorage.removeItem(USER_KEY);
      if (!window.location.pathname.startsWith('/login')) {
        window.location.assign('/login');
      }
    }
    return Promise.reject(error);
  }
);

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as Record<string, unknown> | undefined;
    if (data) {
      if (typeof data.message === 'string' && data.message) return data.message;
      if (typeof data.error === 'string' && data.error) return data.error;
      if (Array.isArray(data.errors) && data.errors.length) {
        return data.errors.map((e) => (typeof e === 'string' ? e : JSON.stringify(e))).join(', ');
      }
    }
    if (error.code === 'ERR_NETWORK') return 'Cannot reach the FactoryPulse backend. Is it running on port 8080?';
    return error.message;
  }
  return error instanceof Error ? error.message : 'Unexpected error';
}

export function unwrapPage<T>(page: Page<T> | T[]): Page<T> {
  if (Array.isArray(page)) {
    return { content: page, page: 0, size: page.length, totalElements: page.length, totalPages: 1, first: true, last: true };
  }
  return page;
}

export function today(): string {
  return new Date().toISOString().slice(0, 10);
}

export function dateOffset(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return date.toISOString().slice(0, 10);
}
