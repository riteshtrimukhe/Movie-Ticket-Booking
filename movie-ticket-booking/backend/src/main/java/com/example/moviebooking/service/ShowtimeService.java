package com.example.moviebooking.service;

import com.example.moviebooking.dto.CreateShowtimeRequest;
import com.example.moviebooking.dto.ShowtimeDTO;
import com.example.moviebooking.entity.Movie;
import com.example.moviebooking.entity.Seat;
import com.example.moviebooking.entity.Showtime;
import com.example.moviebooking.exception.BookingException;
import com.example.moviebooking.repository.MovieRepository;
import com.example.moviebooking.repository.SeatRepository;
import com.example.moviebooking.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final SeatRepository seatRepository;

    public ShowtimeService(
            ShowtimeRepository showtimeRepository,
            MovieRepository movieRepository,
            SeatRepository seatRepository) {
        this.showtimeRepository = showtimeRepository;
        this.movieRepository = movieRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeDTO> findByMovieId(Long movieId) {
        return showtimeRepository.findByMovieId(movieId).stream()
                .filter(s -> s.getShowtime().isAfter(LocalDateTime.now()))
                .map(s -> ShowtimeDTO.builder()
                        .id(s.getId())
                        .movieTitle(s.getMovie().getTitle())
                        .showtime(s.getShowtime())
                        .hall(s.getHall())
                        .price(s.getPrice())
                        .location(s.getLocation())
                        .address(s.getAddress())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ShowtimeDTO findById(Long id) {
        Showtime s = showtimeRepository.findById(id)
                .orElseThrow(() -> new BookingException("Showtime not found with id: " + id));
        return ShowtimeDTO.builder()
                .id(s.getId())
                .movieTitle(s.getMovie().getTitle())
                .showtime(s.getShowtime())
                .hall(s.getHall())
                .price(s.getPrice())
                .location(s.getLocation())
                .address(s.getAddress())
                .build();
    }

    @Transactional
    public ShowtimeDTO createShowtime(CreateShowtimeRequest request) {
        Movie movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new BookingException("Movie not found with id: " + request.getMovieId()));

        Showtime showtime = Showtime.builder()
                .movie(movie)
                .showtime(request.getShowtime())
                .hall(request.getHall())
                .price(request.getPrice())
                .location(request.getLocation())
                .address(request.getAddress())
                .build();

        Showtime savedShowtime = showtimeRepository.save(showtime);

        // Auto-generate 50 seats (A1 to E10)
        List<Seat> seats = new ArrayList<>();
        String[] rows = {"A", "B", "C", "D", "E"};
        for (String row : rows) {
            for (int col = 1; col <= 10; col++) {
                seats.add(Seat.builder()
                        .showtime(savedShowtime)
                        .seatNumber(row + col)
                        .available(true)
                        .build());
            }
        }
        seatRepository.saveAll(seats);

        return ShowtimeDTO.builder()
                .id(savedShowtime.getId())
                .movieTitle(savedShowtime.getMovie().getTitle())
                .showtime(savedShowtime.getShowtime())
                .hall(savedShowtime.getHall())
                .price(savedShowtime.getPrice())
                .location(savedShowtime.getLocation())
                .address(savedShowtime.getAddress())
                .build();
    }
}
