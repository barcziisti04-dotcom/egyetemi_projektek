import { queryOptions, useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { BASE_URL, apiFetch } from './client';

export type BookingStatus = 'pending' | 'accepted' | 'declined';

export interface Booking {
  id: number;
  tableId: number;
  tableName: string;
  userId: number;
  date: string;
  startTime: string;
  endTime: string;
  name: string;
  email: string;
  phone: string;
  headcount: number;
  notes?: string;
  status: BookingStatus;
}

export interface CreateBookingBody {
  tableId: number;
  date: string;
  startTime: string;
  endTime: string;
  name: string;
  email: string;
  phone: string;
  headcount: number;
  notes?: string;
}

export const myBookingsQueryOptions = (token: string) =>
  queryOptions({
    queryKey: ['bookings', 'my'],
    queryFn: async (): Promise<Booking[]> => {
      const res = await apiFetch(`${BASE_URL}/bookings/my`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) throw new Error('Nem sikerült betölteni a foglalásokat');
      return res.json() as Promise<Booking[]>;
    },
    enabled: !!token,
  });

export function useMyBookingsQuery(token: string) {
  return useQuery(myBookingsQueryOptions(token));
}

export const allBookingsQueryOptions = (token: string) =>
  queryOptions({
    queryKey: ['bookings', 'all'],
    queryFn: async (): Promise<Booking[]> => {
      const res = await apiFetch(`${BASE_URL}/bookings`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!res.ok) throw new Error('Nem sikerült betölteni a foglalásokat');
      return res.json() as Promise<Booking[]>;
    },
    enabled: !!token,
  });

export function useAllBookingsQuery(token: string) {
  return useQuery(allBookingsQueryOptions(token));
}

export function useCreateBookingMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (body: CreateBookingBody): Promise<Booking> => {
      const res = await apiFetch(`${BASE_URL}/bookings`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify(body),
      });
      const data = await res.json();
      if (!res.ok) throw new Error((data as { message?: string }).message ?? 'Foglalás sikertelen');
      return data as Booking;
    },
    onSuccess: (_data, variables) => {
      void queryClient.invalidateQueries({ queryKey: ['timeslots', variables.tableId, variables.date] });
      void queryClient.invalidateQueries({ queryKey: ['bookings', 'my'] });
    },
  });
}

export function useUpdateBookingStatusMutation(token: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ id, status }: { id: number; status: 'accepted' | 'declined' }): Promise<Booking> => {
      const res = await apiFetch(`${BASE_URL}/bookings/${id}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
        body: JSON.stringify({ status }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error((data as { message?: string }).message ?? 'Státusz módosítás sikertelen');
      return data as Booking;
    },
    onSuccess: () => { void queryClient.invalidateQueries({ queryKey: ['bookings', 'all'] }); },
  });
}
