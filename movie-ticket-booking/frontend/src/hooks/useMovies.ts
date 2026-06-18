import { useQuery } from '@tanstack/react-query';
import client from '../api/client';

export interface Movie {
  id: number;
  title: string;
  description: string;
  durationMinutes: number;
  releaseDate: string;
}

export interface PageResponse<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  size: number;
  number: number;
}

export function useMovies(page: number, city?: string) {
  return useQuery({
    queryKey: ['movies', page, city],
    queryFn: async () => {
      const cityQuery = city ? `&city=${encodeURIComponent(city)}` : '';
      const response = await client.get<PageResponse<Movie>>(`/movies?page=${page}&size=10${cityQuery}`);
      return response.data;
    },
  });
}
