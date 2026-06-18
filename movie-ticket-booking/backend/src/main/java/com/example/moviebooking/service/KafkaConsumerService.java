package com.example.moviebooking.service;

import com.example.moviebooking.dto.BookingEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class KafkaConsumerService {

    @KafkaListener(topics = "booking-events", groupId = "booking-consumer-group")
    public void consumeBookingEvent(BookingEvent event) {
        log.info("[KAFKA CONSUMER] Received booking event from stream: ID={}, User={}, Showtime={}, Seats={}, Status={}, Timestamp={}",
                event.getBookingId(),
                event.getUserId(),
                event.getShowtimeId(),
                event.getSeatIds(),
                event.getStatus(),
                event.getTimestamp());
    }
}
