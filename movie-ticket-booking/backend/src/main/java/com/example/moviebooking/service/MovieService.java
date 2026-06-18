package com.example.moviebooking.service;

import com.example.moviebooking.dto.MovieDTO;
import com.example.moviebooking.entity.Movie;
import com.example.moviebooking.repository.MovieRepository;
import com.example.moviebooking.dto.PageResponse;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MovieService {

    private final MovieRepository movieRepository;

    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    @Cacheable(value = "movies", key = "#pageable.pageNumber + '-' + #pageable.pageSize + '-' + (#city != null ? #city : '')")
    @Transactional(readOnly = true)
    public PageResponse<MovieDTO> findAll(Pageable pageable, String city) {
        Page<Movie> moviePage;
        if (city != null && !city.trim().isEmpty()) {
            moviePage = movieRepository.findMoviesNearLocation(LocalDateTime.now(), city, pageable);
        } else {
            moviePage = movieRepository.findMoviesWithFutureShowtimes(LocalDateTime.now(), pageable);
        }
        List<MovieDTO> dtoList = moviePage.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return PageResponse.<MovieDTO>builder()
                .content(dtoList)
                .number(moviePage.getNumber())
                .size(moviePage.getSize())
                .totalElements(moviePage.getTotalElements())
                .totalPages(moviePage.getTotalPages())
                .last(moviePage.isLast())
                .first(moviePage.isFirst())
                .numberOfElements(moviePage.getNumberOfElements())
                .empty(moviePage.isEmpty())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<MovieDTO> findAllWithoutFilter(Pageable pageable) {
        Page<Movie> moviePage = movieRepository.findAll(pageable);
        List<MovieDTO> dtoList = moviePage.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return PageResponse.<MovieDTO>builder()
                .content(dtoList)
                .number(moviePage.getNumber())
                .size(moviePage.getSize())
                .totalElements(moviePage.getTotalElements())
                .totalPages(moviePage.getTotalPages())
                .last(moviePage.isLast())
                .first(moviePage.isFirst())
                .numberOfElements(moviePage.getNumberOfElements())
                .empty(moviePage.isEmpty())
                .build();
    }

    @CacheEvict(value = "movies", allEntries = true)
    @Transactional
    public MovieDTO createMovie(MovieDTO movieDTO) {
        Movie movie = Movie.builder()
                .title(movieDTO.getTitle())
                .description(movieDTO.getDescription())
                .durationMinutes(movieDTO.getDurationMinutes())
                .releaseDate(movieDTO.getReleaseDate())
                .build();
        Movie savedMovie = movieRepository.save(movie);
        return convertToDTO(savedMovie);
    }

    private MovieDTO convertToDTO(Movie movie) {
        return MovieDTO.builder()
                .id(movie.getId())
                .title(movie.getTitle())
                .description(movie.getDescription())
                .durationMinutes(movie.getDurationMinutes())
                .releaseDate(movie.getReleaseDate())
                .build();
    }
}
