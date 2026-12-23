package com.dentalclinic.identity;

import com.dentalclinic.identity.AttemptLimiter.Limit;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class LoginService {

    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessions;
    private final AttemptLimiter limiter;
    private final ApplicationEventPublisher events;
    /** Compared when the account does not exist, so that the response takes equally long. */
    private final String unknownAccountHash;

    LoginService(PatientRepository patients, DoctorRepository doctors, PasswordEncoder passwordEncoder,
                 SessionService sessions, AttemptLimiter limiter, ApplicationEventPublisher events) {
        this.patients = patients;
        this.doctors = doctors;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
        this.limiter = limiter;
        this.events = events;
        this.unknownAccountHash = passwordEncoder.encode(SecretTokens.generate());
    }

    @Transactional(noRollbackFor = BusinessException.class)
    TokenPair loginPatient(String phone, String password, String address) {
        Patient patient = authenticate(patients.findByPhone(phone), phone, password, address);
        if (!patient.hasAccount()) {
            throw BusinessException.forbidden("EMAIL_NOT_VERIFIED", "Email nije potvrđen.");
        }
        return open(patient);
    }

    /** Checks the password of a patient whose email may not be verified yet. */
    Patient authenticate(Optional<Patient> candidate, String phone, String password, String address) {
        Optional<Patient> found = candidate.filter(p -> !p.getDeleted());
        checkPassword("patient", phone, address, found.map(Patient::getPassword), password,
                found.map(SessionService::userOf));
        return found.orElseThrow();
    }

    TokenPair open(Patient patient) {
        patient.setActive(true);
        succeeded(SessionService.userOf(patient));
        return sessions.open(patient);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    TokenPair loginDoctor(String email, String password, String address) {
        Optional<Doctor> found = doctors.findByEmailIgnoreCase(email);
        checkPassword("doctor", email, address, found.map(Doctor::getPassword), password,
                found.map(SessionService::userOf));
        Doctor doctor = found.orElseThrow();
        if (!doctor.isEnabled()) {
            throw BusinessException.forbidden("ACCOUNT_DISABLED", "Nalog nije aktivan.");
        }
        succeeded(SessionService.userOf(doctor));
        return sessions.open(doctor);
    }

    private void checkPassword(String kind, String identifier, String address, Optional<String> hash, String password,
                               Optional<AuthenticatedUser> account) {
        String accountKey = kind + ":" + identifier;
        String addressKey = accountKey + ":" + address;
        String detail = kind + " " + AuditEvent.mask(identifier);
        if (limiter.isExhausted(Limit.LOGIN_FROM_ADDRESS, addressKey) || limiter.isExhausted(Limit.LOGIN, accountKey)) {
            events.publishEvent(new AuditEvent(Action.LOGIN_BLOCKED, account.orElse(null), detail));
            throw AttemptLimiter.tooMany();
        }
        boolean correct = passwordEncoder.matches(password, hash.filter(h -> !h.isBlank()).orElse(unknownAccountHash));
        if (!correct || hash.isEmpty()) {
            limiter.record(Limit.LOGIN_FROM_ADDRESS, addressKey);
            limiter.record(Limit.LOGIN, accountKey);
            events.publishEvent(new AuditEvent(Action.LOGIN_FAILED, account.orElse(null), detail));
            throw BusinessException.unauthenticated("BAD_CREDENTIALS", "Pogrešni podaci za prijavu.");
        }
        limiter.clear(Limit.LOGIN_FROM_ADDRESS, addressKey);
    }

    private void succeeded(AuthenticatedUser user) {
        events.publishEvent(new AuditEvent(Action.LOGIN_SUCCEEDED, user, null));
    }
}
