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
public class BookingEvent implements Serializable {
    private Long bookingId;
    private String userId;
    private Long showtimeId;
    private List<Long> seatIds;
    private String status;
    private LocalDateTime timestamp;
}
