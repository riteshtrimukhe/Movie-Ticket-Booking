package com.example.moviebooking.controller;

import com.example.moviebooking.dto.SeatDTO;
import com.example.moviebooking.service.SeatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/showtimes")
public class SeatController {

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @GetMapping("/{showtimeId}/seats")
    public ResponseEntity<List<SeatDTO>> getSeatsByShowtime(@PathVariable Long showtimeId) {
        List<SeatDTO> seats = seatService.findByShowtimeId(showtimeId);
        return ResponseEntity.ok(seats);
    }
}
