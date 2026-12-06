package com.eauction.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eauction.entity.EmailVerificationToken;
import com.eauction.entity.User;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    void deleteByUser(User user);
}
