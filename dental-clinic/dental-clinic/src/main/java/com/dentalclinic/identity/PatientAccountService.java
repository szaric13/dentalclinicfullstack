package com.dentalclinic.identity;

import com.dentalclinic.identity.AttemptLimiter.Limit;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and everything else a patient proves with a code sent to the phone. */
@Service
@RequiredArgsConstructor
class PatientAccountService {

    private final PatientRepository patients;
    private final PasswordEncoder passwordEncoder;
    private final PhoneCodeService codes;
    private final PasswordService passwords;
    private final AttemptLimiter limiter;
    private final ApplicationEventPublisher events;

    @Transactional
    void register(RegistrationRequest request, String address) {
        PasswordRules.check(request.password());
        limiter.require(Limit.CODE_FROM_ADDRESS, address);
        patients.findByPhone(request.phone()).ifPresent(existing -> {
            // A code must not activate a password chosen by somebody else, so an unverified account is never reused.
            throw Boolean.TRUE.equals(existing.getPhoneVerified())
                    ? BusinessException.conflict("PHONE_TAKEN", "Broj telefona već postoji. Prijavite se.")
                    : BusinessException.conflict("ACCOUNT_NOT_VERIFIED", "Nalog sa ovim brojem već postoji, ali nije "
                    + "potvrđen. Postavite lozinku preko opcije „Zaboravljena lozinka“.");
        });
        if (patients.existsByEmailIgnoreCase(request.email())) {
            throw BusinessException.conflict("EMAIL_TAKEN", "Email već postoji.");
        }
        limiter.require(Limit.CODE_TO_RECIPIENT, request.phone());
        Patient patient = patients.save(Patient.builder()
                .phone(request.phone()).password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().strip()).lastName(request.lastName().strip())
                .email(request.email()).dateOfBirth(request.dateOfBirth()).notes(request.notes())
                .active(false).deleted(false).emailVerified(false).phoneVerified(false).build());
        codes.issue(patient);
        events.publishEvent(new AuditEvent(Action.PATIENT_REGISTERED, SessionService.userOf(patient), null));
    }

    @Transactional(noRollbackFor = BusinessException.class)
    void verifyPhone(String phone, String code, String address) {
        Patient patient = redeem(phone, code, address);
        patient.setPhoneVerified(true);
        patient.setActive(true);
        events.publishEvent(new AuditEvent(Action.PHONE_VERIFIED, SessionService.userOf(patient), null));
    }

    /** The caller learns nothing about whether the account exists. */
    @Transactional
    void resendVerificationCode(String phone, String address) {
        sendCode(phone, address, false);
    }

    @Transactional
    void requestPasswordReset(String phone, String address) {
        sendCode(phone, address, true);
    }

    /** Also the way for patients entered by the clinic to get their first password. */
    @Transactional(noRollbackFor = BusinessException.class)
    void resetPassword(String phone, String code, String newPassword, String address) {
        PasswordRules.check(newPassword);
        Patient patient = redeem(phone, code, address);
        patient.setPhoneVerified(true);
        patient.setActive(true);
        passwords.set(patient, newPassword, Action.PASSWORD_RESET);
    }

    private void sendCode(String phone, String address, boolean evenIfVerified) {
        limiter.require(Limit.CODE_FROM_ADDRESS, address);
        limiter.require(Limit.CODE_TO_RECIPIENT, phone);
        patients.findAndLockByPhone(phone)
                .filter(p -> !p.getDeleted())
                .filter(p -> evenIfVerified || !Boolean.TRUE.equals(p.getPhoneVerified()))
                .ifPresentOrElse(codes::issue, () -> passwordEncoder.encode("000000")); // equally slow either way
    }

    private Patient redeem(String phone, String code, String address) {
        if (limiter.isExhausted(Limit.GUESS_FROM_ADDRESS, address)) {
            throw AttemptLimiter.tooMany();
        }
        return patients.findAndLockByPhone(phone)
                .filter(p -> !p.getDeleted())
                .filter(p -> codes.redeem(p, code))
                .orElseThrow(() -> {
                    limiter.record(Limit.GUESS_FROM_ADDRESS, address);
                    return BusinessException.invalid("INVALID_CODE", "Neispravan ili istekao kod.");
                });
    }
}
