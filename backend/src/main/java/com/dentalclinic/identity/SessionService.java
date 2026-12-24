package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import com.dentalclinic.staff.Doctor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Sessions are chains of single-use refresh tokens. If a token that was already exchanged turns up again, either
 * the thief or the owner holds a copy, so all sessions of the user end.
 */
@Service
@RequiredArgsConstructor
class SessionService {

    /** Two browser tabs, or a retry after a lost response, may use a token twice within moments. */
    private static final Duration REUSE_TOLERANCE = Duration.ofSeconds(30);

    private final RefreshTokenRepository tokens;
    private final JwtService jwtService;
    private final IdentityProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    static AuthenticatedUser userOf(Patient patient) {
        return new AuthenticatedUser(patient.getId(), Role.PATIENT);
    }

    static AuthenticatedUser userOf(Doctor doctor) {
        return new AuthenticatedUser(doctor.getId(), doctor.isAdmin() ? Role.ADMIN : Role.DOCTOR);
    }

    @Transactional
    TokenPair open(Patient patient) {
        return open(patient, null, userOf(patient));
    }

    @Transactional
    TokenPair open(Doctor doctor) {
        return open(null, doctor, userOf(doctor));
    }

    @Transactional(noRollbackFor = BusinessException.class)
    TokenPair refreshPatient(String refreshToken) {
        RefreshToken token = exchange(refreshToken, true);
        if (token.getPatient().getDeleted()) {
            throw invalid();
        }
        return open(token.getPatient());
    }

    @Transactional(noRollbackFor = BusinessException.class)
    TokenPair refreshDoctor(String refreshToken) {
        RefreshToken token = exchange(refreshToken, false);
        if (!token.getDoctor().isEnabled()) {
            throw invalid();
        }
        return open(token.getDoctor());
    }

    /** Unknown tokens are ignored: the caller wanted to be signed out, and is. */
    @Transactional
    void close(String refreshToken) {
        tokens.findAndLock(SecretTokens.hash(refreshToken)).filter(t -> !t.getRevoked()).ifPresent(t -> {
            t.revoke();
            events.publishEvent(new AuditEvent(Action.LOGOUT, ownerOf(t), null));
        });
    }

    @Transactional
    void closeAll(AuthenticatedUser user) {
        if (user.role() == Role.PATIENT) {
            tokens.revokeAllOfPatient(user.id());
        } else {
            tokens.revokeAllOfDoctor(user.id());
        }
    }

    private RefreshToken exchange(String refreshToken, boolean forPatient) {
        LocalDateTime now = LocalDateTime.now(clock);
        RefreshToken token = tokens.findAndLock(SecretTokens.hash(refreshToken)).orElseThrow(SessionService::invalid);
        if ((token.getPatient() != null) != forPatient) {
            throw invalid();
        }
        if (token.getRotatedAt() != null && token.getRotatedAt().isBefore(now.minus(REUSE_TOLERANCE))) {
            closeAll(ownerOf(token));
            events.publishEvent(new AuditEvent(Action.SESSION_TOKEN_REUSED, ownerOf(token), null));
        }
        if (token.getRevoked() || !token.getExpiryDate().isAfter(now)) {
            throw invalid();
        }
        token.rotate(now);
        return token;
    }

    private TokenPair open(Patient patient, Doctor doctor, AuthenticatedUser user) {
        String refreshToken = SecretTokens.generate();
        LocalDateTime now = LocalDateTime.now(clock);
        tokens.save(new RefreshToken(patient, doctor, SecretTokens.hash(refreshToken), now,
                now.plus(properties.refreshTokenLifetime())));
        return new TokenPair(jwtService.issue(user), refreshToken);
    }

    private static AuthenticatedUser ownerOf(RefreshToken token) {
        return token.getPatient() != null ? userOf(token.getPatient()) : userOf(token.getDoctor());
    }

    private static BusinessException invalid() {
        return BusinessException.unauthenticated("INVALID_SESSION", "Sesija je istekla. Prijavite se ponovo.");
    }
}
