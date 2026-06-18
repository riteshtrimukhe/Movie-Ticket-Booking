package com.example.moviebooking.controller;

import com.example.moviebooking.dto.MovieDTO;
import com.example.moviebooking.service.MovieService;
import com.example.moviebooking.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<MovieDTO>> getAllMovies(
            @RequestParam(required = false) String city,
            @PageableDefault(size = 10) Pageable pageable) {
        PageResponse<MovieDTO> movies = movieService.findAll(pageable, city);
        return ResponseEntity.ok(movies);
    }

    @GetMapping("/all")
    public ResponseEntity<PageResponse<MovieDTO>> getAllMoviesWithoutFilter(
            @PageableDefault(size = 100) Pageable pageable) {
        PageResponse<MovieDTO> movies = movieService.findAllWithoutFilter(pageable);
        return ResponseEntity.ok(movies);
    }

    @PostMapping
    public ResponseEntity<MovieDTO> createMovie(@Valid @RequestBody MovieDTO movieDTO) {
        MovieDTO created = movieService.createMovie(movieDTO);
        return ResponseEntity.ok(created);
    }
}
