package com.example.moviebooking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {
    private String status;
    private String message;
    private Long bookingId;
    private String razorpayOrderId;
    private Integer amount; // in paise
    private String currency;
    private String keyId;
}
