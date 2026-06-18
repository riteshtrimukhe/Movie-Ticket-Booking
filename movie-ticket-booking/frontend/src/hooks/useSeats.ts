import { useQuery } from '@tanstack/react-query';
import client from '../api/client';

export interface Seat {
  id: number;
  seatNumber: string;
  available: boolean;
}

export function useSeats(showtimeId: number | undefined) {
  return useQuery({
    queryKey: ['seats', showtimeId],
    queryFn: async () => {
      if (!showtimeId) return [];
      const response = await client.get<Seat[]>(`/showtimes/${showtimeId}/seats`);
      return response.data;
    },
    enabled: !!showtimeId,
  });
}
