import { useMutation, useQueryClient } from '@tanstack/react-query';
import client from '../api/client';

export interface BookingRequest {
  showtimeId: number;
  seatIds: number[];
  userId: string;
}

export interface BookingResponse {
  status: string;
  message: string;
  bookingId: number;
  razorpayOrderId: string;
  amount: number;
  currency: string;
  keyId: string;
}

export function useBookSeats() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (request: BookingRequest) => {
      const response = await client.post<BookingResponse>('/bookings', request);
      return response.data;
    },
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ['seats', variables.showtimeId] });
    },
  });
}
