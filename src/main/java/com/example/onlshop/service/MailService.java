package com.example.onlshop.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    // Gửi ở luồng khác để thời gian phản hồi không lộ email có tồn tại hay không
    public void sendResetLink(String to, String link) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(to);
        mail.setSubject("OnlShop - Đặt lại mật khẩu");
        mail.setText("Bấm vào liên kết sau để đặt lại mật khẩu (hết hạn sau 15 phút):\n" + link
                + "\n\nNếu bạn không yêu cầu, hãy bỏ qua email này.");
        CompletableFuture.runAsync(() -> mailSender.send(mail))
                .exceptionally(e -> {
                    log.error("Gửi email đặt lại mật khẩu thất bại", e);
                    return null;
                });
    }
}
