package com.example.moviebooking.service;

import com.example.moviebooking.dto.*;
import com.example.moviebooking.entity.Role;
import com.example.moviebooking.entity.User;
import com.example.moviebooking.exception.BookingException;
import com.example.moviebooking.repository.UserRepository;
import com.example.moviebooking.security.JwtTokenProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate redisTemplate;

    private static final String REDIS_REFRESH_PREFIX = "refresh_token:";

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            StringRedisTemplate redisTemplate) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public MessageResponse register(RegisterRequest registerRequest) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new BookingException("Username is already taken!");
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new BookingException("Email is already in use!");
        }

        User user = User.builder()
                .username(registerRequest.getUsername())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(Role.ROLE_USER)
                .build();

        userRepository.save(user);
        return new MessageResponse("User registered successfully!");
    }

    public JwtResponse login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = (User) authentication.getPrincipal();

        String accessToken = jwtTokenProvider.generateAccessToken(user.getUsername());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getUsername());

        // Store refresh token in Redis with expiration
        String redisKey = REDIS_REFRESH_PREFIX + refreshToken;
        redisTemplate.opsForValue().set(
                redisKey,
                user.getUsername(),
                jwtTokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        return JwtResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    public TokenRefreshResponse refresh(TokenRefreshRequest refreshRequest) {
        String requestRefreshToken = refreshRequest.getRefreshToken();

        // 1. Validate JWT signature and expiration
        if (!jwtTokenProvider.validateToken(requestRefreshToken)) {
            throw new BookingException("Invalid or expired refresh token!");
        }

        // 2. Check if token exists in Redis (i.e. not blacklisted or logged out)
        String redisKey = REDIS_REFRESH_PREFIX + requestRefreshToken;
        String username = redisTemplate.opsForValue().get(redisKey);
        if (username == null) {
            throw new BookingException("Refresh token does not exist or has been revoked!");
        }

        // 3. Delete old refresh token (rotation)
        redisTemplate.delete(redisKey);

        // 4. Generate new access and refresh tokens
        String newAccessToken = jwtTokenProvider.generateAccessToken(username);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(username);

        // 5. Store new refresh token in Redis
        String newRedisKey = REDIS_REFRESH_PREFIX + newRefreshToken;
        redisTemplate.opsForValue().set(
                newRedisKey,
                username,
                jwtTokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        return TokenRefreshResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .build();
    }

    public MessageResponse logout(String refreshToken) {
        if (refreshToken != null) {
            String redisKey = REDIS_REFRESH_PREFIX + refreshToken;
            redisTemplate.delete(redisKey);
        }
        return new MessageResponse("User logged out successfully!");
    }
}
