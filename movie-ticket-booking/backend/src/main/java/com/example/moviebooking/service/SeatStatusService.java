package com.example.moviebooking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SeatStatusService {

    private static final Logger logger = LoggerFactory.getLogger(SeatStatusService.class);

    // Map of showtimeId -> list of active SSE emitters watching that showtime
    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    /**
     * Subscribe a new client to seat-status events for the given showtime.
     */
    public SseEmitter subscribe(Long showtimeId) {
        SseEmitter emitter = new SseEmitter(300_000L); // 5-minute timeout

        emitters.computeIfAbsent(showtimeId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        // Clean up when the client disconnects
        emitter.onCompletion(() -> removeEmitter(showtimeId, emitter));
        emitter.onTimeout(() -> removeEmitter(showtimeId, emitter));
        emitter.onError(e -> removeEmitter(showtimeId, emitter));

        // Send an initial "connected" event so the browser knows the stream is alive
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"status\":\"connected\",\"showtimeId\":" + showtimeId + "}"));
        } catch (IOException e) {
            removeEmitter(showtimeId, emitter);
        }

        return emitter;
    }

    /**
     * Broadcast a seat-status change to all clients watching the given showtime.
     *
     * @param showtimeId the showtime whose seats changed
     * @param seatIds    the IDs of the affected seats
     * @param status     "RESERVED" (amber) or "AVAILABLE" (released)
     */
    public void broadcastSeatUpdate(Long showtimeId, List<Long> seatIds, String status) {
        CopyOnWriteArrayList<SseEmitter> showtimeEmitters = emitters.get(showtimeId);
        if (showtimeEmitters == null || showtimeEmitters.isEmpty()) return;

        String payload = "{\"seatIds\":" + seatIds + ",\"status\":\"" + status + "\"}";
        List<SseEmitter> deadEmitters = new ArrayList<>();

        for (SseEmitter emitter : showtimeEmitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("seat-update")
                        .data(payload));
            } catch (Exception e) {
                deadEmitters.add(emitter);
            }
        }

        showtimeEmitters.removeAll(deadEmitters);
        logger.debug("Broadcast {} for seats {} on showtime {}", status, seatIds, showtimeId);
    }

    /**
     * Send a heartbeat ping every 30 seconds to keep SSE connections alive
     * and detect stale/dead connections.
     */
    @Scheduled(fixedRate = 30_000)
    public void sendHeartbeats() {
        emitters.forEach((showtimeId, showtimeEmitters) -> {
            if (showtimeEmitters.isEmpty()) return;
            List<SseEmitter> deadEmitters = new ArrayList<>();
            for (SseEmitter emitter : showtimeEmitters) {
                try {
                    emitter.send(SseEmitter.event().name("heartbeat").data("{}"));
                } catch (Exception e) {
                    deadEmitters.add(emitter);
                }
            }
            showtimeEmitters.removeAll(deadEmitters);
        });
    }

    private void removeEmitter(Long showtimeId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> showtimeEmitters = emitters.get(showtimeId);
        if (showtimeEmitters != null) {
            showtimeEmitters.remove(emitter);
        }
    }
}
