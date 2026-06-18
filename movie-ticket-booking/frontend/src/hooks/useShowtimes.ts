import { useQuery } from '@tanstack/react-query';
import client from '../api/client';

export interface Showtime {
  id: number;
  movieTitle: string;
  showtime: string;
  hall: string;
  price: number;
  location: string;
  address: string;
}

export function useShowtimes(movieId: number | undefined) {
  return useQuery({
    queryKey: ['showtimes', movieId],
    queryFn: async () => {
      if (!movieId) return [];
      const response = await client.get<Showtime[]>(`/showtimes?movieId=${movieId}`);
      return response.data;
    },
    enabled: !!movieId,
  });
}

export function useShowtimeDetails(showtimeId: number | undefined) {
  return useQuery({
    queryKey: ['showtime', showtimeId],
    queryFn: async () => {
      if (!showtimeId) return null;
      const response = await client.get<Showtime>(`/showtimes/${showtimeId}`);
      return response.data;
    },
    enabled: !!showtimeId,
  });
}
