package com.example.moviebooking.service;

import com.example.moviebooking.dto.SeatDTO;
import com.example.moviebooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SeatService {

    private final SeatRepository seatRepository;

    public SeatService(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<SeatDTO> findByShowtimeId(Long showtimeId) {
        return seatRepository.findByShowtimeId(showtimeId).stream()
                .map(s -> SeatDTO.builder()
                        .id(s.getId())
                        .seatNumber(s.getSeatNumber())
                        .available(s.getAvailable())
                        .build())
                .collect(Collectors.toList());
    }
}
