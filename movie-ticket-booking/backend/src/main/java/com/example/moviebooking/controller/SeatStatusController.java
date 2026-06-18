package com.example.moviebooking.controller;

import com.example.moviebooking.service.SeatStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Exposes a Server-Sent Events (SSE) endpoint that broadcasts real-time seat
 * availability changes to all clients watching a given showtime.
 *
 * Mapped under /api/seats which is already permitAll() in SecurityConfig.
 */
@RestController
@RequestMapping("/api/seats")
public class SeatStatusController {

    private final SeatStatusService seatStatusService;

    public SeatStatusController(SeatStatusService seatStatusService) {
        this.seatStatusService = seatStatusService;
    }

    /**
     * GET /api/seats/stream/{showtimeId}
     * Opens an SSE stream. The client will receive "seat-update" events whenever
     * a seat for this showtime is reserved or released.
     */
    @GetMapping("/stream/{showtimeId}")
    public SseEmitter streamSeatUpdates(@PathVariable Long showtimeId) {
        return seatStatusService.subscribe(showtimeId);
    }
}
