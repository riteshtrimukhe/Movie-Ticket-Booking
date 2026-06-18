package com.example.moviebooking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingConfirmation implements Serializable {
    private Long bookingId;
    private String userId;
    private String email;
    private String movieTitle;
    private LocalDateTime showtime;
    private String hall;
    private List<String> seatNumbers;
    private LocalDateTime bookingTime;
}
