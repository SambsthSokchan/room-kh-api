package com.roomkh;

import com.roomkh.entity.User;
import com.roomkh.exception.BadRequestException;
import com.roomkh.repository.UserRepository;
import com.roomkh.service.PasswordResetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<JavaMailSender> sender = mock(ObjectProvider.class);
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(users, encoder, jdbc, sender);
    }

    @Test
    void unknownEmailDoesNotCreateAToken() {
        when(users.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
        service.requestReset(" Unknown@example.com ");
        verifyNoInteractions(jdbc, sender);
    }

    @Test
    void sendsSixDigitOtpByEmailAndStoresOnlyItsHash() {
        User user = User.builder().userId(42L).email("user@example.com").build();
        JavaMailSender mail = mock(JavaMailSender.class);
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(sender.getIfAvailable()).thenReturn(mail);
        service.requestReset("user@example.com");
        verify(jdbc).update(startsWith("INSERT INTO password_reset_tokens"), matches("[0-9a-f]{64}"), eq(42L), any());
        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, timeout(2000)).send(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getText()).containsPattern("\\b\\d{6}\\b");
    }

    @Test
    void blankMailHostSkipsSendingAndStillStoresOtpHash() {
        User user = User.builder().userId(42L).email("user@example.com").build();
        JavaMailSenderImpl mail = spy(new JavaMailSenderImpl());
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(sender.getIfAvailable()).thenReturn(mail);
        service.requestReset("user@example.com");
        verify(jdbc).update(startsWith("INSERT INTO password_reset_tokens"), matches("[0-9a-f]{64}"), eq(42L), any());
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void matchingPasswordsConsumeOtpAndUpdatePassword() {
        User user = User.builder().userId(42L).build();
        when(jdbc.query(startsWith("DELETE FROM password_reset_tokens"), any(RowMapper.class), any(), any()))
                .thenReturn(List.of(42L));
        when(users.findById(42L)).thenReturn(Optional.of(user));
        when(encoder.encode("newpassword")).thenReturn("encoded");
        service.resetPassword("123456", "newpassword", "newpassword");
        assertThat(user.getPasswordHash()).isEqualTo("encoded");
        verify(users).save(user);
        verify(jdbc).update("DELETE FROM password_reset_tokens WHERE user_id = ?", 42L);
    }

    @Test
    void nonSixDigitOtpIsRejectedWithoutQueryingDatabase() {
        assertThatThrownBy(() -> service.resetPassword("token", "newpassword", "newpassword"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(jdbc, users, encoder);
    }

    @Test
    void invalidOrConsumedOtpIsRejected() {
        when(jdbc.query(startsWith("DELETE FROM password_reset_tokens"), any(RowMapper.class), any(), any()))
                .thenReturn(List.of());
        assertThatThrownBy(() -> service.resetPassword("123456", "newpassword", "newpassword"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(users, encoder);
    }

    @Test
    void mismatchedPasswordsDoNotConsumeOtp() {
        assertThatThrownBy(() -> service.resetPassword("123456", "newpassword", "different"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(jdbc, users, encoder);
    }
}