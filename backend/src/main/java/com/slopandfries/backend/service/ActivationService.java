package com.slopandfries.backend.service;

import com.slopandfries.backend.model.ActivationToken;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.ActivationTokenRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Account activation: the e-mail with the link (this class) and the confirmation of the link.
@Service
@Slf4j
public class ActivationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ActivationTokenRepository tokens;
    private final UserRepository users;
    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendUrl;
    private final Duration validity;

    public ActivationService(ActivationTokenRepository tokens, UserRepository users,
                             JavaMailSender mailSender,
                             @Value("${app.mail.from:no-reply@slopandfries.com}") String from,
                             @Value("${app.frontend-url:http://localhost:4200}") String frontendUrl,
                             @Value("${app.activation.expiration-hours:24}") long expirationHours) {
        this.tokens = tokens;
        this.users = users;
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl.endsWith("/")
                ? frontendUrl.substring(0, frontendUrl.length() - 1)
                : frontendUrl;
        this.validity = Duration.ofHours(expirationHours);
    }

    // Creates a token and e-mails the link. If the e-mail cannot be sent the exception rolls back
    // the surrounding registration, so nobody is left with an account that can never be activated.
    @Transactional
    public void sendActivationEmail(User user) {
        String rawToken = newToken();

        ActivationToken token = new ActivationToken();
        token.setTokenHash(hash(rawToken));
        token.setUser(user);
        token.setExpiresAt(Instant.now().plus(validity));
        tokens.save(token);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("Activate your Slop & Fries account");
        message.setText("Hi " + user.getUsername() + ",\n\n"
                + "Thanks for registering. Open the link below to activate your account "
                + "(valid for " + validity.toHours() + " hours):\n\n"
                + frontendUrl + "/auth/activate?token=" + rawToken + "\n\n"
                + "If you did not create an account, you can ignore this e-mail.");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error("Could not send the activation e-mail for user {}", user.getUsername(), e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the activation e-mail. Please try again later.");
        }
    }

    // Confirms the link from the e-mail: enables the account and uses up the token.
    // The same message for an unknown, used or expired token, so nothing can be guessed from it.
    @Transactional
    public User activate(String rawToken) {
        ActivationToken token = tokens.findByTokenHash(hash(rawToken.trim()))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This activation link is invalid or has expired."));

        User user = token.getUser();
        user.setEnabled(true);
        users.save(user);
        tokens.deleteByUserId(user.getId());
        return user;
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
