import { queryOptions, useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import type { TableItem, TableType, TableCategory, TableColor } from '../types/Table';
import { BASE_URL, apiFetch } from './client';

async function fetchTables(): Promise<TableItem[]> {
  const res = await apiFetch(`${BASE_URL}/tables`);
  if (!res.ok) throw new Error('Nem sikerült betölteni az asztalokat');
  return res.json() as Promise<TableItem[]>;
}

export const tablesQueryOptions = queryOptions({
  queryKey: ['tables'],
  queryFn: fetchTables,
});

export function useTablesQuery() {
  return useQuery(tablesQueryOptions);
}

export interface CreateTableBody {
  name?: string;
  type: TableType;
  category: TableCategory;
  color: TableColor;
  status: number;
  position: { x: number; y: number };
  isLocked: boolean;
}

export function useCreateTableMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (body: CreateTableBody): Promise<TableItem> => {
      const res = await apiFetch(`${BASE_URL}/tables`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify(body),
      });
      const data = await res.json();
      if (!res.ok) throw new Error((data as { message?: string }).message ?? 'Létrehozás sikertelen');
      return data as TableItem;
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['tables'] }); },
  });
}

export interface UpdateTableBody {
  name?: string;
  type?: TableType;
  category?: TableCategory;
  color?: TableColor;
  status?: number;
  isLocked?: boolean;
}

export function useUpdateTableMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ id, body }: { id: number; body: UpdateTableBody }): Promise<TableItem> => {
      const res = await apiFetch(`${BASE_URL}/tables/${id}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify(body),
      });
      const data = await res.json();
      if (!res.ok) throw new Error((data as { message?: string }).message ?? 'Szerkesztés sikertelen');
      return data as TableItem;
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['tables'] }); },
  });
}

export function useUpdatePositionMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ id, x, y }: { id: number; x: number; y: number }): Promise<TableItem> => {
      const res = await apiFetch(`${BASE_URL}/tables/${id}/position`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify({ x, y }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error((data as { message?: string }).message ?? 'Pozíció mentése sikertelen');
      return data as TableItem;
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['tables'] }); },
  });
}

export function useDeleteTableMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (id: number): Promise<void> => {
      const res = await apiFetch(`${BASE_URL}/tables/${id}`, {
        method: 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) {
        const data = await res.json();
        throw new Error((data as { message?: string }).message ?? 'Törlés sikertelen');
      }
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['tables'] }); },
  });
}
