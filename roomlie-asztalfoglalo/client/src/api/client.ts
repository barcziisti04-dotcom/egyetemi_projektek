export const BASE_URL = import.meta.env.VITE_API_URL as string;

const NEPTUN = import.meta.env.VITE_NEPTUN_CODE as string | undefined;

export function apiFetch(url: string, init?: RequestInit): Promise<Response> {
  const headers = new Headers(init?.headers as HeadersInit | undefined);
  if (NEPTUN) headers.set('X-Neptun-Code', NEPTUN);
  return fetch(url, { ...init, headers });
}
