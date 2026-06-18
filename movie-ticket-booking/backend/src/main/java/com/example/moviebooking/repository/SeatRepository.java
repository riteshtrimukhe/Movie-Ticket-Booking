package com.example.moviebooking.repository;

import com.example.moviebooking.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByIdInAndShowtimeId(List<Long> seatIds, Long showtimeId);
    List<Seat> findByShowtimeId(Long showtimeId);
    List<Seat> findByShowtimeIdAndAvailableTrue(Long showtimeId);
}
