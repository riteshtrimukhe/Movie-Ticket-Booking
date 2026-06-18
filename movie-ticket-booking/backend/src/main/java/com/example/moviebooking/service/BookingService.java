package com.example.moviebooking.service;

import com.example.moviebooking.dto.*;
import com.example.moviebooking.entity.*;
import com.example.moviebooking.exception.BookingException;
import com.example.moviebooking.repository.BookingRepository;
import com.example.moviebooking.repository.SeatRepository;
import com.example.moviebooking.repository.ShowtimeRepository;
import com.example.moviebooking.repository.UserRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.redisson.RedissonMultiLock;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);

    private final RedissonClient redissonClient;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final ShowtimeRepository showtimeRepository;
    private final UserRepository userRepository;
    private final RabbitTemplate rabbitTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private final SeatStatusService seatStatusService;

    @Value("${razorpay.key-id}")
    private String razorpayKeyId;

    @Value("${razorpay.key-secret}")
    private String razorpayKeySecret;

    public BookingService(RedissonClient redissonClient,
                          SeatRepository seatRepository,
                          BookingRepository bookingRepository,
                          ShowtimeRepository showtimeRepository,
                          UserRepository userRepository,
                          RabbitTemplate rabbitTemplate,
                          KafkaTemplate<String, Object> kafkaTemplate,
                          PlatformTransactionManager transactionManager,
                          SeatStatusService seatStatusService) {
        this.redissonClient = redissonClient;
        this.seatRepository = seatRepository;
        this.bookingRepository = bookingRepository;
        this.showtimeRepository = showtimeRepository;
        this.userRepository = userRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.seatStatusService = seatStatusService;
    }

    public BookingResponse bookSeats(BookingRequest request) {
        Long showtimeId = request.getShowtimeId();
        List<Long> seatIds = request.getSeatIds();

        // Retrieve user from security context
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BookingException("Authenticated user not found"));

        // 1. Sort seat IDs to avoid deadlocks
        List<Long> sortedSeatIds = seatIds.stream().sorted().collect(Collectors.toList());

        // 2. Create list of RLock objects
        RLock[] locks = sortedSeatIds.stream()
                .map(seatId -> redissonClient.getLock("seat-lock:" + seatId))
                .toArray(RLock[]::new);

        // 3. Obtain RedissonMultiLock
        RedissonMultiLock multiLock = new RedissonMultiLock(locks);

        boolean isLocked = false;
        try {
            // Try to acquire lock, wait up to 3 seconds, hold lock for 10 seconds
            isLocked = multiLock.tryLock(3, 10, TimeUnit.SECONDS);
            if (!isLocked) {
                throw new BookingException("Seats are being booked by another user");
            }

            BookingResponse response = transactionTemplate.execute(status -> {
                // 4. Fetch seats inside the lock
                List<Seat> seats = seatRepository.findByIdInAndShowtimeId(sortedSeatIds, showtimeId);
                if (seats.size() != sortedSeatIds.size()) {
                    throw new BookingException("Some seats do not exist for this showtime");
                }

                // 5. Check if any seat is already booked
                for (Seat seat : seats) {
                    if (!seat.getAvailable()) {
                        throw new BookingException("Seat " + seat.getSeatNumber() + " is already booked");
                    }
                }

                // 6. Mark seats as temporarily unavailable (reserved)
                seats.forEach(seat -> seat.setAvailable(false));
                seatRepository.saveAll(seats);

                // Fetch Showtime for confirmation details
                Showtime showtime = showtimeRepository.findById(showtimeId)
                        .orElseThrow(() -> new BookingException("Showtime not found"));

                if (showtime.getShowtime().isBefore(LocalDateTime.now())) {
                    throw new BookingException("This showtime has already passed. You cannot book tickets for past showtimes.");
                }

                // 7. Create booking in PENDING_PAYMENT status
                Booking booking = Booking.builder()
                        .user(user)
                        .bookingTime(LocalDateTime.now())
                        .status("PENDING_PAYMENT")
                        .build();

                List<BookingSeat> bookingSeats = new ArrayList<>();
                for (Seat seat : seats) {
                    bookingSeats.add(BookingSeat.builder()
                            .booking(booking)
                            .seat(seat)
                            .build());
                }
                booking.setBookingSeats(bookingSeats);

                // Calculate total ticket amount dynamically using the showtime price
                java.math.BigDecimal ticketPrice = showtime.getPrice() != null ? showtime.getPrice() : java.math.BigDecimal.ZERO;
                int ticketPriceInPaise = ticketPrice.multiply(new java.math.BigDecimal("100")).intValue();
                int totalAmountInPaise = seats.size() * ticketPriceInPaise;

                // 8. Create Razorpay Order
                String razorpayOrderId = null;
                try {
                    // Initialize RazorpayClient using Key ID and Secret
                    RazorpayClient razorpay = new RazorpayClient(razorpayKeyId, razorpayKeySecret);

                    JSONObject orderRequest = new JSONObject();
                    orderRequest.put("amount", totalAmountInPaise);
                    orderRequest.put("currency", "INR");
                    orderRequest.put("receipt", "booking_receipt_" + System.currentTimeMillis());

                    com.razorpay.Order order = razorpay.orders.create(orderRequest);
                    razorpayOrderId = order.get("id");
                } catch (RazorpayException e) {
                    logger.error("Failed to create Razorpay order", e);
                    throw new BookingException("Failed to initiate payment gateway: " + e.getMessage());
                }

                booking.setRazorpayOrderId(razorpayOrderId);
                Booking savedBooking = bookingRepository.save(booking);

                // 9. Return pending response with payment details
                return BookingResponse.builder()
                        .status("PENDING")
                        .message("Order created. Complete payment to confirm booking.")
                        .bookingId(savedBooking.getId())
                        .razorpayOrderId(razorpayOrderId)
                        .amount(totalAmountInPaise)
                        .currency("INR")
                        .keyId(razorpayKeyId)
                        .build();
            });

            // 10. Broadcast RESERVED event AFTER transaction commits (inside lock but after execute())
            seatStatusService.broadcastSeatUpdate(showtimeId, sortedSeatIds, "RESERVED");

            return response;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BookingException("Booking process was interrupted");
        } finally {
            // 11. Unlock held locks
            if (isLocked) {
                multiLock.unlock();
            }
        }
    }

    @Transactional
    public BookingResponse verifyPayment(PaymentVerificationRequest verifyRequest) {
        Booking booking = bookingRepository.findById(verifyRequest.getBookingId())
                .orElseThrow(() -> new BookingException("Booking not found"));

        if (!"PENDING_PAYMENT".equals(booking.getStatus())) {
            throw new BookingException("Booking is not pending payment");
        }

        try {
            // Verify Razorpay payment signature
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", verifyRequest.getRazorpayOrderId());
            options.put("razorpay_payment_id", verifyRequest.getRazorpayPaymentId());
            options.put("razorpay_signature", verifyRequest.getRazorpaySignature());

            // verifyPaymentSignature returns true if valid, or throws RazorpayException if invalid
            boolean isValid = Utils.verifyPaymentSignature(options, razorpayKeySecret);
            if (!isValid) {
                throw new BookingException("Payment signature validation failed");
            }

            // Update booking details
            booking.setStatus("CONFIRMED");
            booking.setRazorpayPaymentId(verifyRequest.getRazorpayPaymentId());
            booking.setRazorpaySignature(verifyRequest.getRazorpaySignature());
            Booking savedBooking = bookingRepository.save(booking);

            // Retrieve list of seats and showtime for notifications
            List<Seat> seats = booking.getBookingSeats().stream()
                    .map(BookingSeat::getSeat)
                    .collect(Collectors.toList());
            Showtime showtime = seats.get(0).getShowtime();

            // Send message to RabbitMQ for email confirmation
            List<String> seatNumbers = seats.stream().map(Seat::getSeatNumber).collect(Collectors.toList());
            BookingConfirmation confirmation = BookingConfirmation.builder()
                    .bookingId(savedBooking.getId())
                    .userId(booking.getUser().getUsername())
                    .email(booking.getUser().getEmail())
                    .movieTitle(showtime.getMovie().getTitle())
                    .showtime(showtime.getShowtime())
                    .hall(showtime.getHall())
                    .seatNumbers(seatNumbers)
                    .bookingTime(savedBooking.getBookingTime())
                    .build();
            rabbitTemplate.convertAndSend("booking.exchange", "booking.confirm", confirmation);

            // Send event to Kafka for streaming
            List<Long> seatIds = seats.stream().map(Seat::getId).collect(Collectors.toList());
            BookingEvent event = BookingEvent.builder()
                    .bookingId(savedBooking.getId())
                    .userId(booking.getUser().getUsername())
                    .showtimeId(showtime.getId())
                    .seatIds(seatIds)
                    .status("CONFIRMED")
                    .timestamp(LocalDateTime.now())
                    .build();
            kafkaTemplate.send("booking-events", event.getBookingId().toString(), event);

            return BookingResponse.builder()
                    .status("SUCCESS")
                    .message("Booking confirmed successfully")
                    .bookingId(savedBooking.getId())
                    .build();

        } catch (RazorpayException | BookingException e) {
            logger.error("Payment verification failed", e);
            // Mark booking as FAILED and release seats
            booking.setStatus("FAILED");
            bookingRepository.save(booking);

            List<Seat> seats = booking.getBookingSeats().stream()
                    .map(BookingSeat::getSeat)
                    .collect(Collectors.toList());
            seats.forEach(seat -> seat.setAvailable(true));
            seatRepository.saveAll(seats);

            return BookingResponse.builder()
                    .status("ERROR")
                    .message("Payment verification failed: " + e.getMessage())
                    .bookingId(booking.getId())
                    .build();
        }
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found"));

        if (!"PENDING_PAYMENT".equals(booking.getStatus())) {
            throw new BookingException("Only pending bookings can be cancelled");
        }

        // Mark booking as CANCELLED
        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);

        // Immediately release the reserved seats
        List<Seat> seats = booking.getBookingSeats().stream()
                .map(BookingSeat::getSeat)
                .collect(Collectors.toList());

        Long showtimeId = seats.isEmpty() ? null : seats.get(0).getShowtime().getId();
        List<Long> seatIds = seats.stream().map(Seat::getId).collect(Collectors.toList());

        seats.forEach(seat -> seat.setAvailable(true));
        seatRepository.saveAll(seats);

        logger.info("Booking {} cancelled by user. {} seat(s) released.", bookingId, seats.size());

        // Broadcast AVAILABLE so other clients immediately see seats open up
        if (showtimeId != null) {
            seatStatusService.broadcastSeatUpdate(showtimeId, seatIds, "AVAILABLE");
        }

        return BookingResponse.builder()
                .status("CANCELLED")
                .message("Booking cancelled and seats released successfully.")
                .bookingId(bookingId)
                .build();
    }

    // Run every 60 seconds to clean up reservations that failed to pay in time
    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void checkExpiredBookings() {
        LocalDateTime expiryThreshold = LocalDateTime.now().minusMinutes(5);
        List<Booking> expiredBookings = bookingRepository.findByStatusAndBookingTimeBefore("PENDING_PAYMENT", expiryThreshold);

        if (!expiredBookings.isEmpty()) {
            logger.info("Found {} expired bookings pending payment. Releasing seats...", expiredBookings.size());
            for (Booking booking : expiredBookings) {
                booking.setStatus("EXPIRED");
                bookingRepository.save(booking);

                List<Seat> seats = booking.getBookingSeats().stream()
                        .map(BookingSeat::getSeat)
                        .collect(Collectors.toList());

                Long showtimeId = seats.isEmpty() ? null : seats.get(0).getShowtime().getId();
                List<Long> seatIds = seats.stream().map(Seat::getId).collect(Collectors.toList());

                seats.forEach(seat -> seat.setAvailable(true));
                seatRepository.saveAll(seats);

                // Broadcast AVAILABLE so watching clients immediately see the seat freed
                if (showtimeId != null) {
                    seatStatusService.broadcastSeatUpdate(showtimeId, seatIds, "AVAILABLE");
                }
            }
        }
    }
}
