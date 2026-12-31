package com.seatsaver.service;

import com.seatsaver.config.JwtUtil;
import com.seatsaver.dto.Dtos.*;
import com.seatsaver.model.User;
import com.seatsaver.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("An account with this email already exists.");
        }

        User.Role role = User.Role.EMPLOYEE;
        if (req.role() != null && !req.role().isBlank()) {
            try {
                role = User.Role.valueOf(req.role().trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                role = User.Role.EMPLOYEE;
            }
        }

        String dept = (req.department() == null || req.department().isBlank()) ? "Engineering" : req.department().trim();
        long count = userRepository.count() + 1;
        String empCode = String.format("EMP-%03d", count);

        User user = new User(
                req.name().trim(),
                email,
                passwordEncoder.encode(req.password()),
                role,
                dept,
                empCode
        );
        user = userRepository.save(user);
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, UserDto.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, UserDto.from(user));
    }
}
