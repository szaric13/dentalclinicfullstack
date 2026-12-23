package com.dentalclinic.identity;

import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
class IdentityMaintenance {

    /** Earlier versions gave this password to doctors, and it is in the public Git history. */
    private static final String LEAKED_PASSWORD = "doktor123";

    private final DoctorRepository doctors;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final IdentityProperties properties;
    private final Clock clock;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void checkDoctorAccounts() {
        if (!properties.adminEmail().isBlank()) {
            doctors.findByEmailIgnoreCase(properties.adminEmail().strip()).ifPresentOrElse(d -> d.setAdmin(true),
                    () -> log.warn("ADMIN_EMAIL does not match any doctor"));
        }
        for (Doctor doctor : doctors.findByDeletedFalseAndActiveTrueOrderById()) {
            if (passwordEncoder.matches(LEAKED_PASSWORD, doctor.getPassword())) {
                log.error("Doctor {} still has the publicly known default password. Change it now", doctor.getId());
            }
        }
    }

    @Scheduled(fixedDelayString = "24h", initialDelayString = "10m")
    @Transactional
    public void deleteExpiredTokens() {
        LocalDateTime before = LocalDateTime.now(clock).minusDays(30);
        refreshTokens.deleteExpiredBefore(before);
        resetTokens.deleteExpiredBefore(before);
    }
}
