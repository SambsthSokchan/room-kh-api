package com.roomkh.service;

import com.roomkh.exception.BadRequestException;
import com.roomkh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {
    private static final int OTP_BOUND = 1_000_000;
    private static final int OTP_EXPIRATION_MINUTES = 10;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT)).ifPresent(user -> {
            String otp = String.format("%06d", random.nextInt(OTP_BOUND));

            jdbcTemplate.update("DELETE FROM password_reset_tokens WHERE user_id = ? OR expires_at <= ?",
                    user.getUserId(), OffsetDateTime.now());
            jdbcTemplate.update("INSERT INTO password_reset_tokens (token_hash, user_id, expires_at) VALUES (?, ?, ?)",
                    hash(otp), user.getUserId(), OffsetDateTime.now().plusMinutes(OTP_EXPIRATION_MINUTES));

            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null || (sender instanceof JavaMailSenderImpl impl && !StringUtils.hasText(impl.getHost()))) {
                log.warn("SMTP is not configured; password reset OTP for {}: {}", user.getEmail(), otp);
            } else {
                String toEmail = user.getEmail();
                CompletableFuture.runAsync(() -> {
                    try {
                        SimpleMailMessage message = new SimpleMailMessage();
                        message.setTo(toEmail);
                        message.setSubject("RoomKH password reset");
                        message.setText("Your RoomKH password reset OTP is: " + otp
                                + "\nIt expires in " + OTP_EXPIRATION_MINUTES + " minutes.");
                        sender.send(message);
                    } catch (Exception ex) {
                        log.error("Failed to send password reset OTP email to {}", toEmail, ex);
                    }
                });
            }
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new BadRequestException("Passwords do not match");
        }
        String otp = token == null ? "" : token.trim();
        if (!otp.matches("\\d{6}")) {
            throw new BadRequestException("Invalid or expired reset OTP");
        }
        var users = jdbcTemplate.query(
                "DELETE FROM password_reset_tokens WHERE token_hash = ? AND expires_at > ? RETURNING user_id",
                (rs, row) -> rs.getLong(1), hash(otp), OffsetDateTime.now());
        if (users.isEmpty()) {
            throw new BadRequestException("Invalid or expired reset OTP");
        }
        var user = userRepository.findById(users.getFirst())
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset OTP"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        jdbcTemplate.update("DELETE FROM password_reset_tokens WHERE user_id = ?", user.getUserId());
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}