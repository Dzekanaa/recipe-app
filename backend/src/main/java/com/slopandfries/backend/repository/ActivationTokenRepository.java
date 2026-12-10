package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.ActivationToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivationTokenRepository extends JpaRepository<ActivationToken, Long> {

    Optional<ActivationToken> findByTokenHash(String tokenHash);

    void deleteByUserId(Long userId);
}
