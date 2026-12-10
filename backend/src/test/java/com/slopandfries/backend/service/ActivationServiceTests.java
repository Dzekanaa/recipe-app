package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.model.ActivationToken;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.ActivationTokenRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Optional;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ActivationServiceTests {

    @Mock
    private ActivationTokenRepository tokens;

    @Mock
    private UserRepository users;

    @Mock
    private JavaMailSender mailSender;

    private ActivationService service;

    @BeforeEach
    void setUp() {
        service = new ActivationService(tokens, users, mailSender, "no-reply@test.com",
                "http://localhost:4200/", 24);
    }

    @Test
    void emailsTheActivationLinkAndStoresOnlyTheHashOfTheToken() {
        service.sendActivationEmail(user("zoki", "zoki@example.com"));

        ArgumentCaptor<ActivationToken> saved = ArgumentCaptor.forClass(ActivationToken.class);
        verify(tokens).save(saved.capture());
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());

        String text = mail.getValue().getText();
        assertThat(mail.getValue().getTo()).containsExactly("zoki@example.com");
        assertThat(text).contains("http://localhost:4200/auth/activate?token=");

        Matcher matcher = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(text);
        assertThat(matcher.find()).isTrue();
        String rawToken = matcher.group(1);
        assertThat(saved.getValue().getTokenHash())
                .isEqualTo(ActivationService.hash(rawToken))
                .isNotEqualTo(rawToken);
        assertThat(saved.getValue().getExpiresAt()).isAfter(Instant.now().plus(Duration.ofHours(23)));
    }

    @Test
    void failsWithServiceUnavailableWhenTheEmailCannotBeSent() {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> service.sendActivationEmail(user("zoki", "zoki@example.com")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void activatesTheAccountAndUsesUpTheToken() {
        User user = user("zoki", "zoki@example.com");
        user.setId(7L);
        when(tokens.findByTokenHash(ActivationService.hash("abc")))
                .thenReturn(Optional.of(token(user, Instant.now().plus(Duration.ofHours(1)))));

        User result = service.activate("abc");

        assertThat(result.isEnabled()).isTrue();
        verify(users).save(user);
        verify(tokens).deleteByUserId(7L);
    }

    @Test
    void rejectsAnExpiredToken() {
        User user = user("zoki", "zoki@example.com");
        when(tokens.findByTokenHash(ActivationService.hash("abc")))
                .thenReturn(Optional.of(token(user, Instant.now().minus(Duration.ofMinutes(1)))));

        assertBadRequest("abc");
        assertThat(user.isEnabled()).isFalse();
        verify(users, never()).save(any());
    }

    @Test
    void rejectsAnUnknownToken() {
        when(tokens.findByTokenHash(ActivationService.hash("nope"))).thenReturn(Optional.empty());

        assertBadRequest("nope");
        verify(users, never()).save(any());
    }

    private void assertBadRequest(String rawToken) {
        assertThatThrownBy(() -> service.activate(rawToken))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private static ActivationToken token(User user, Instant expiresAt) {
        ActivationToken token = new ActivationToken();
        token.setUser(user);
        token.setExpiresAt(expiresAt);
        return token;
    }

    private static User user(String username, String email) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        return user;
    }
}
