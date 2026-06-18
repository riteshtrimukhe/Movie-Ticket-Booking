package com.example.moviebooking.controller;

import com.example.moviebooking.dto.ShowtimeDTO;
import com.example.moviebooking.service.ShowtimeService;
import com.example.moviebooking.dto.CreateShowtimeRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/showtimes")
public class ShowtimeController {

    private final ShowtimeService showtimeService;

    public ShowtimeController(ShowtimeService showtimeService) {
        this.showtimeService = showtimeService;
    }

    @GetMapping
    public ResponseEntity<List<ShowtimeDTO>> getShowtimesByMovie(@RequestParam Long movieId) {
        List<ShowtimeDTO> showtimes = showtimeService.findByMovieId(movieId);
        return ResponseEntity.ok(showtimes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShowtimeDTO> getShowtimeById(@PathVariable Long id) {
        ShowtimeDTO showtime = showtimeService.findById(id);
        return ResponseEntity.ok(showtime);
    }

    @PostMapping
    public ResponseEntity<ShowtimeDTO> createShowtime(@Valid @RequestBody CreateShowtimeRequest request) {
        ShowtimeDTO created = showtimeService.createShowtime(request);
        return ResponseEntity.ok(created);
    }
}
