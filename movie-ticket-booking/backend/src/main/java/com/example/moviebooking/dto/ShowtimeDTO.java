package com.example.moviebooking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShowtimeDTO implements Serializable {
    private Long id;
    private String movieTitle;
    private LocalDateTime showtime;
    private String hall;
    private BigDecimal price;
    private String location;
    private String address;
}
