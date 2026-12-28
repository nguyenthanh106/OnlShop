package com.example.onlshop.service;

import com.example.onlshop.dto.*;
import com.example.onlshop.entity.RefreshToken;
import com.example.onlshop.entity.Role;
import com.example.onlshop.entity.User;
import com.example.onlshop.exception.DuplicateResourceException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.exception.UnauthorizedException;
import com.example.onlshop.repos.RefreshTokenRepository;
import com.example.onlshop.repos.UserRepository;
import com.example.onlshop.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.jwt.refresh-token-expiration-days}")
    private long refreshTokenExpirationDays;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email '" + email + "' đã được đăng ký");
        }

        // Luôn gán mặc định USER — tuyệt đối không nhận role từ client
        User newUser = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .phone(req.phone())
                .role(Role.USER)
                .build();

        User saved = userRepository.save(newUser);
        return issueTokenPair(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User account = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Email hoặc mật khẩu không đúng"));

        if (!passwordEncoder.matches(req.password(), account.getPasswordHash())) {
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }

        return issueTokenPair(account);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest req) {
        RefreshToken stored = refreshTokenRepository.findByToken(req.refreshToken())
                .orElseThrow(() -> new UnauthorizedException("Refresh token không hợp lệ"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token đã hết hạn hoặc đã bị thu hồi");
        }

        // Thu hồi token cũ và cấp cặp token mới (token rotation)
        stored.setRevoked(true);
        return issueTokenPair(stored.getUser());
    }

    @Transactional
    public void logout(RefreshTokenRequest req) {
        refreshTokenRepository.findByToken(req.refreshToken())
                .ifPresent(rt -> rt.setRevoked(true));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        User account = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        return UserResponse.from(account);
    }

    private AuthResponse issueTokenPair(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenValue = jwtService.generateRefreshToken();

        RefreshToken refreshEntity = RefreshToken.builder()
                .user(user)
                .token(refreshTokenValue)
                .expiresAt(Instant.now().plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshEntity);

        return new AuthResponse(
                "Bearer",
                accessToken,
                jwtService.getAccessTokenExpirationMs(),
                refreshTokenValue,
                UserResponse.from(user)
        );
    }
}
