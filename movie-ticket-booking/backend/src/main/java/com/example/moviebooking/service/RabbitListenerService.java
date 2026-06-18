package com.example.moviebooking.service;

import com.example.moviebooking.dto.BookingConfirmation;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class RabbitListenerService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    public RabbitListenerService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @RabbitListener(queues = "booking.confirm.queue")
    public void receiveConfirmation(BookingConfirmation confirmation) {
        log.info("[RABBITMQ WORKER] Received booking confirmation: ID={}, User={}, Email={}, Movie={}, Showtime={}, Seats={}",
                confirmation.getBookingId(),
                confirmation.getUserId(),
                confirmation.getEmail(),
                confirmation.getMovieTitle(),
                confirmation.getShowtime(),
                confirmation.getSeatNumbers());

        if (fromEmail == null || fromEmail.trim().isEmpty() || confirmation.getEmail() == null) {
            log.warn("[RABBITMQ WORKER] Gmail SMTP credentials are not configured or email is missing. Skipping actual email delivery.");
            log.info("[RABBITMQ WORKER] Simulated email successfully sent to: {}", confirmation.getEmail());
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(confirmation.getEmail());
            helper.setSubject("CineWave - Booking Confirmation (ID: " + confirmation.getBookingId() + ")");

            String htmlContent = buildHtmlContent(confirmation);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("[RABBITMQ WORKER] Email confirmation sent successfully via Gmail SMTP to: {}", confirmation.getEmail());
        } catch (MessagingException | org.springframework.mail.MailException e) {
            log.error("[RABBITMQ WORKER] Failed to send email via Gmail SMTP: {}", e.getMessage());
        }
    }

    private String buildHtmlContent(BookingConfirmation conf) {
        return "<div style='font-family: Arial, sans-serif; background-color: #0f0f1b; color: #ffffff; padding: 20px; border-radius: 8px; max-width: 600px;'>"
                + "<h2 style='color: #00ffcc;'>CineWave Booking Confirmation</h2>"
                + "<p>Hello <strong>" + conf.getUserId() + "</strong>,</p>"
                + "<p>Thank you for booking with CineWave! Your ticket has been confirmed. Below are your booking details:</p>"
                + "<table style='color: #ffffff; border-collapse: collapse; width: 100%;'>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Booking ID:</td><td><strong>#" + conf.getBookingId() + "</strong></td></tr>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Movie:</td><td><strong>" + conf.getMovieTitle() + "</strong></td></tr>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Showtime:</td><td><strong>" + conf.getShowtime().toString().replace("T", " ") + "</strong></td></tr>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Hall:</td><td><strong>" + conf.getHall() + "</strong></td></tr>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Seats:</td><td><strong style='color: #00ffcc;'>" + String.join(", ", conf.getSeatNumbers()) + "</strong></td></tr>"
                + "<tr><td style='padding: 8px 0; color: #a0a0a0;'>Booking Time:</td><td><strong>" + conf.getBookingTime().toString().replace("T", " ") + "</strong></td></tr>"
                + "</table>"
                + "<hr style='border: 1px solid #1f1f2e; margin-top: 20px;'>"
                + "<p style='font-size: 12px; color: #a0a0a0; margin-top: 20px;'>This is an automated email confirmation from CineWave booking system. Enjoy your movie!</p>"
                + "</div>";
    }
}
