import { queryOptions, useQuery } from '@tanstack/react-query';
import { BASE_URL, apiFetch } from './client';

export interface Timeslot {
  startTime: string;
  endTime: string;
  isAvailable: boolean;
}

async function fetchTimeslots(tableId: number, date: string): Promise<Timeslot[]> {
  const res = await apiFetch(`${BASE_URL}/tables/${tableId}/timeslots?date=${date}`);
  if (!res.ok) throw new Error('Nem sikerült betölteni az időpontokat');
  return res.json() as Promise<Timeslot[]>;
}

export function timeslotsQueryOptions(tableId: number, date: string) {
  return queryOptions({
    queryKey: ['timeslots', tableId, date],
    queryFn: () => fetchTimeslots(tableId, date),
    enabled: !!tableId && !!date,
  });
}

export function useTimeslotsQuery(tableId: number, date: string) {
  return useQuery(timeslotsQueryOptions(tableId, date));
}
