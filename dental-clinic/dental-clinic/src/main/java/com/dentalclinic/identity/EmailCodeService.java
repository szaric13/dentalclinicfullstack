package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Six-digit codes that prove ownership of an email address. A code is worthless after five wrong guesses, ten minutes or
 * one use. Callers must hold the patient's lock, or parallel guesses would not all be counted.
 */
@Component
@RequiredArgsConstructor
class EmailCodeService {

    private static final Duration LIFETIME = Duration.ofMinutes(10);
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random = new SecureRandom();
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    void issue(Patient patient) {
        String code = "%06d".formatted(random.nextInt(1_000_000));
        LocalDateTime expiry = LocalDateTime.now(clock).plus(LIFETIME);
        patient.setVerificationCode(passwordEncoder.encode(code));
        patient.setVerificationCodeExpiry(expiry);
        patient.setVerificationCodeAttempts(0);
        events.publishEvent(new EmailCodeIssued(patient.getEmail(), code, expiry.toInstant(ZoneOffset.UTC)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    boolean redeem(Patient patient, String code) {
        if (patient.getVerificationCode() == null
                || patient.getVerificationCodeAttempts() >= MAX_ATTEMPTS
                || !patient.getVerificationCodeExpiry().isAfter(LocalDateTime.now(clock))) {
            return false;
        }
        if (!passwordEncoder.matches(code, patient.getVerificationCode())) {
            patient.setVerificationCodeAttempts(patient.getVerificationCodeAttempts() + 1);
            return false;
        }
        patient.setVerificationCode(null);
        patient.setVerificationCodeExpiry(null);
        return true;
    }
}
