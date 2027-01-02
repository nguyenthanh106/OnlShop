package com.example.onlshop.service;

import com.example.onlshop.entity.PasswordResetToken;
import com.example.onlshop.exception.BadRequestException;
import com.example.onlshop.repos.PasswordResetTokenRepository;
import com.example.onlshop.repos.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class PasswordResetService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            Instant now = Instant.now();
            // Mỗi tài khoản tối đa 1 email mỗi phút
            if (tokenRepository.existsByUserAndCreatedAtAfter(user, now.minus(1, ChronoUnit.MINUTES))) return;

            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            tokenRepository.invalidateAll(user);
            tokenRepository.save(PasswordResetToken.builder()
                    .user(user)
                    .tokenHash(hash(token))
                    .expiresAt(now.plus(15, ChronoUnit.MINUTES))
                    .createdAt(now)
                    .build());
            mailService.sendResetLink(user.getEmail(), frontendUrl + "/reset-password?token=" + token);
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken stored = tokenRepository.findByTokenHash(hash(token))
                .filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(PasswordResetService::invalidLink);
        var user = stored.getUser();
        if (tokenRepository.markUsed(stored.getId()) == 0) throw invalidLink();

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRepository.revokeSessions(user);
    }

    private static BadRequestException invalidLink() {
        return new BadRequestException("Liên kết không hợp lệ hoặc đã hết hạn");
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
