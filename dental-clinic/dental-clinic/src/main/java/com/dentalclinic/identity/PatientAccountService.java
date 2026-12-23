package com.dentalclinic.identity;

import com.dentalclinic.identity.AttemptLimiter.Limit;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.patient.PatientService;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.email.EmailDelivery;
import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration, which the patient finishes with a code sent to the email address. While no email can be sent, the
 * account is open at once and nothing proves that the address is right.
 */
@Service
@RequiredArgsConstructor
class PatientAccountService {

    private final PatientRepository patients;
    private final PatientService patientService;
    private final PasswordEncoder passwordEncoder;
    private final EmailCodeService codes;
    private final LoginService loginService;
    private final EmailDelivery emailDelivery;
    private final AttemptLimiter limiter;
    private final ApplicationEventPublisher events;

    boolean isCodeRequired() {
        return emailDelivery.isAvailable();
    }

    /** May be repeated until the code is entered, because the address could have been mistyped. */
    @Transactional
    void register(RegistrationRequest request, String address) {
        PasswordRules.check(request.password());
        limiter.require(Limit.CODE_FROM_ADDRESS, address);
        Patient patient = patients.findAndLockByPhone(request.phone())
                .map(this::requireUnfinished).orElseGet(Patient::new);
        patientService.assignEmail(patient, request.email());
        limiter.require(Limit.CODE_TO_RECIPIENT, request.email());
        patient.setPhone(request.phone());
        patient.setPassword(passwordEncoder.encode(request.password()));
        patient.setFirstName(request.firstName().strip());
        patient.setLastName(request.lastName().strip());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setNotes(request.notes());
        patient.setActive(!isCodeRequired());
        Patient saved = patients.save(patient);
        if (isCodeRequired()) {
            codes.issue(saved);
        }
        events.publishEvent(new AuditEvent(Action.PATIENT_REGISTERED, SessionService.userOf(saved), null));
    }

    /**
     * Needs the password too: a code must not activate a password that somebody else chose for this address.
     * Whoever has both is signed in.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    TokenPair verifyEmail(String phone, String password, String code, String address) {
        Patient patient = loginService.authenticate(patients.findAndLockByPhone(phone), phone, password, address);
        if (!patient.isVerified()) {
            redeem(patient, code, address);
            patient.setEmailVerified(true);
            events.publishEvent(new AuditEvent(Action.EMAIL_VERIFIED, SessionService.userOf(patient), null));
        }
        return loginService.open(patient);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    void resendCode(String phone, String password, String address) {
        requireEmailDelivery();
        Patient patient = loginService.authenticate(patients.findAndLockByPhone(phone), phone, password, address);
        if (patient.isVerified() || patient.getEmail() == null) {
            return;
        }
        limiter.require(Limit.CODE_FROM_ADDRESS, address);
        limiter.require(Limit.CODE_TO_RECIPIENT, patient.getEmail());
        codes.issue(patient);
    }

    private void redeem(Patient patient, String code, String address) {
        if (limiter.isExhausted(Limit.GUESS_FROM_ADDRESS, address)) {
            throw AttemptLimiter.tooMany();
        }
        if (!codes.redeem(patient, code)) {
            limiter.record(Limit.GUESS_FROM_ADDRESS, address);
            throw BusinessException.invalid("INVALID_CODE", "Neispravan ili istekao kod.");
        }
    }

    private void requireEmailDelivery() {
        if (!emailDelivery.isAvailable()) {
            throw BusinessException.unavailable("EMAIL_UNAVAILABLE",
                    "Trenutno ne možemo da pošaljemo email. Pozovite nas telefonom.");
        }
    }

    private Patient requireUnfinished(Patient existing) {
        if (existing.hasAccount() || existing.getDeleted()) {
            throw BusinessException.conflict("PHONE_TAKEN", "Broj telefona već postoji. Prijavite se.");
        }
        if (existing.isUnfinishedRegistration()) {
            return existing;
        }
        requireEmailDelivery(); // the only way into a record of the clinic is a link to the address it knows
        // Entered by the clinic: only the address that the clinic wrote down leads to these appointments.
        throw existing.getEmail() == null
                ? BusinessException.conflict("ACCOUNT_WITHOUT_EMAIL", "Ordinacija već ima Vaše podatke, ali ne i Vaš "
                + "email. Pozovite nas da ga upišemo, pa ćete moći da postavite lozinku.")
                : BusinessException.conflict("ACCOUNT_NOT_VERIFIED", "Ordinacija već ima Vaše podatke. Postavite "
                + "lozinku preko linka koji šaljemo na email.");
    }
}
