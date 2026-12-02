import { createContext, useContext, useMemo, useState, type ReactNode } from 'react';
import { api, REFRESH_KEY, TOKEN_KEY, USER_KEY } from './api';
import type { AuthResponse, User } from './types';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  can: (permission: string) => boolean;
  hasRole: (role: string) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function readUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as User) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(readUser);
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_KEY));

  const value = useMemo<AuthContextValue>(() => {
    const permissions = new Set((user?.roles ?? []).flatMap((role) => role.permissions ?? []));
    const roles = new Set((user?.roles ?? []).map((role) => role.name));
    return {
      user,
      token,
      can: (permission: string) => permissions.has(permission) || roles.has('ROLE_ADMIN') || roles.has('ADMIN'),
      hasRole: (role: string) => roles.has(role) || roles.has(`ROLE_${role}`),
      async login(username: string, password: string) {
        const { data } = await api.post<AuthResponse>('/auth/login', { username, password });
        localStorage.setItem(TOKEN_KEY, data.accessToken);
        localStorage.setItem(REFRESH_KEY, data.refreshToken);
        localStorage.setItem(USER_KEY, JSON.stringify(data.user));
        setToken(data.accessToken);
        setUser(data.user);
      },
      logout() {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_KEY);
        localStorage.removeItem(USER_KEY);
        setToken(null);
        setUser(null);
      }
    };
  }, [user, token]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) throw new Error('useAuth must be used inside AuthProvider');
  return value;
}
