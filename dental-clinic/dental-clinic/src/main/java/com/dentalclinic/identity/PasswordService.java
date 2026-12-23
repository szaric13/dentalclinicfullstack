package com.dentalclinic.identity;

import com.dentalclinic.identity.AttemptLimiter.Limit;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientEmailChanged;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.email.EmailDelivery;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorCreated;
import com.dentalclinic.staff.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** A new password, however it was set, ends all sessions and invalidates all outstanding reset links. */
@Service
@RequiredArgsConstructor
class PasswordService {

    private static final Duration RESET_LIFETIME = Duration.ofHours(1);
    private static final Duration INVITATION_LIFETIME = Duration.ofDays(3);

    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final PasswordResetTokenRepository resetTokens;
    private final SessionService sessions;
    private final PasswordEncoder passwordEncoder;
    private final AttemptLimiter limiter;
    private final EmailDelivery emailDelivery;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /** The caller learns nothing about whether the account exists. */
    @Transactional
    void requestPatientReset(String email, String address) {
        limitRequests(email, address);
        patients.findByEmailIgnoreCase(email).filter(p -> !p.getDeleted())
                .ifPresent(p -> sendLink(p, null, p.getEmail(), RESET_LIFETIME));
    }

    @Transactional
    void requestDoctorReset(String email, String address) {
        limitRequests(email, address);
        doctors.findByEmailIgnoreCase(email).filter(Doctor::isEnabled)
                .ifPresent(d -> sendLink(null, d, d.getEmail(), RESET_LIFETIME));
    }

    /** A new doctor chooses the first password; nobody else ever knows it. */
    @EventListener
    @Transactional
    public void on(DoctorCreated event) {
        Doctor doctor = doctors.findById(event.doctorId()).orElseThrow();
        sendLink(null, doctor, doctor.getEmail(), INVITATION_LIFETIME);
    }

    @EventListener
    @Transactional
    public void on(PatientEmailChanged event) {
        resetTokens.invalidateAllOfPatient(event.patientId());
    }

    @Transactional
    void reset(String token, String newPassword, String address) {
        PasswordRules.check(newPassword);
        if (limiter.isExhausted(Limit.GUESS_FROM_ADDRESS, address)) {
            throw AttemptLimiter.tooMany();
        }
        PasswordResetToken resetToken = resetTokens.findAndLock(SecretTokens.hash(token))
                .filter(t -> t.isUsable(LocalDateTime.now(clock)))
                .orElseThrow(() -> {
                    limiter.record(Limit.GUESS_FROM_ADDRESS, address);
                    return BusinessException.invalid("INVALID_RESET_LINK", "Link je neispravan, istekao ili iskorišćen.");
                });
        if (resetToken.getPatient() != null) {
            // Only the owner of the address can have the link. This is how patients entered by the clinic get an account.
            resetToken.getPatient().setEmailVerified(true);
            resetToken.getPatient().setActive(true);
            set(resetToken.getPatient(), newPassword, Action.PASSWORD_RESET);
        } else {
            set(resetToken.getDoctor(), newPassword, Action.PASSWORD_RESET);
        }
    }

    @Transactional
    void change(AuthenticatedUser user, String currentPassword, String newPassword) {
        PasswordRules.check(newPassword);
        if (user.role() == Role.PATIENT) {
            Patient patient = patients.findById(user.id()).orElseThrow(PasswordService::wrongPassword);
            requireCurrent(user, currentPassword, patient.getPassword());
            set(patient, newPassword, Action.PASSWORD_CHANGED);
        } else {
            Doctor doctor = doctors.findById(user.id()).orElseThrow(PasswordService::wrongPassword);
            requireCurrent(user, currentPassword, doctor.getPassword());
            set(doctor, newPassword, Action.PASSWORD_CHANGED);
        }
    }

    @Transactional
    void set(Patient patient, String newPassword, Action action) {
        patient.setPassword(passwordEncoder.encode(newPassword));
        AuthenticatedUser user = SessionService.userOf(patient);
        events.publishEvent(new AuditEvent(action, user, null));
        resetTokens.invalidateAllOfPatient(patient.getId());
        sessions.closeAll(user);
    }

    private void set(Doctor doctor, String newPassword, Action action) {
        doctor.setPassword(passwordEncoder.encode(newPassword));
        AuthenticatedUser user = SessionService.userOf(doctor);
        events.publishEvent(new AuditEvent(action, user, null));
        resetTokens.invalidateAllOfDoctor(doctor.getId());
        sessions.closeAll(user);
    }

    private void requireCurrent(AuthenticatedUser user, String password, String hash) {
        String key = "change:" + user.role() + ":" + user.id();
        if (limiter.isExhausted(Limit.LOGIN_FROM_ADDRESS, key)) {
            throw AttemptLimiter.tooMany();
        }
        if (!passwordEncoder.matches(password, hash)) {
            limiter.record(Limit.LOGIN_FROM_ADDRESS, key);
            throw wrongPassword();
        }
    }

    private void sendLink(Patient patient, Doctor doctor, String email, Duration lifetime) {
        String token = SecretTokens.generate();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime expiry = now.plus(lifetime);
        resetTokens.save(new PasswordResetToken(patient, doctor, SecretTokens.hash(token), now, expiry));
        events.publishEvent(new PasswordResetRequested(email, token, expiry.toInstant(ZoneOffset.UTC)));
    }

    private void limitRequests(String email, String address) {
        if (!emailDelivery.isAvailable()) {
            throw BusinessException.unavailable("EMAIL_UNAVAILABLE",
                    "Trenutno ne možemo da pošaljemo email. Pozovite nas telefonom.");
        }
        limiter.require(Limit.CODE_FROM_ADDRESS, address);
        limiter.require(Limit.CODE_TO_RECIPIENT, email);
    }

    private static BusinessException wrongPassword() {
        return BusinessException.invalid("WRONG_PASSWORD", "Trenutna lozinka nije ispravna.");
    }
}
