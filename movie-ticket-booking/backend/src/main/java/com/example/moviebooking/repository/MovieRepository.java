package com.example.moviebooking.repository;

import com.example.moviebooking.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findAll(Pageable pageable);

    @Query("SELECT DISTINCT m FROM Movie m LEFT JOIN Showtime s ON s.movie = m WHERE s.id IS NULL OR s.showtime > :now")
    Page<Movie> findMoviesWithFutureShowtimes(@Param("now") LocalDateTime now, Pageable pageable);

    @Query("SELECT m FROM Movie m WHERE EXISTS (SELECT s FROM Showtime s WHERE s.movie = m AND s.showtime > :now) OR NOT EXISTS (SELECT s FROM Showtime s WHERE s.movie = m) " +
           "ORDER BY (CASE WHEN EXISTS (SELECT s FROM Showtime s WHERE s.movie = m AND s.location = :city AND s.showtime > :now) THEN 1 ELSE 0 END) DESC, m.id DESC")
    Page<Movie> findMoviesNearLocation(@Param("now") LocalDateTime now, @Param("city") String city, Pageable pageable);
}
