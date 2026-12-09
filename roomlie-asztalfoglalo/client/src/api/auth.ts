import { BASE_URL, apiFetch } from './client';
import type { User } from '../store/authSlice';

export interface AuthResponse {
  token: string;
  user: User;
}

export async function apiRegister(name: string, email: string, password: string): Promise<{ user: User }> {
  const res = await apiFetch(`${BASE_URL}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email, password }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.message ?? 'Regisztráció sikertelen');
  return data as { user: User };
}

export async function apiLogin(email: string, password: string): Promise<AuthResponse> {
  const res = await apiFetch(`${BASE_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.message ?? 'Bejelentkezés sikertelen');
  return data as AuthResponse;
}

export async function apiLogout(token: string): Promise<void> {
  await apiFetch(`${BASE_URL}/auth/logout`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}` },
  });
}
