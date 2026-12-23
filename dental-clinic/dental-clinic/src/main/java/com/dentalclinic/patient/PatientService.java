package com.dentalclinic.patient;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    public Optional<Patient> findByPhone(String phone) {
        return patientRepository.findByPhone(phone);
    }

    public Patient getById(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> BusinessException.invalid("ACCOUNT_RULE", "Pacijent nije pronađen"));
    }

    public boolean existsByPhone(String phone) {
        return patientRepository.existsByPhone(phone);
    }

    @Transactional
    public Patient registerPatient(String phone, String rawPassword, String firstName,
                                   String lastName, String email, LocalDate dateOfBirth, String notes) {

        if (existsByPhone(phone)) {
            Patient existing = patientRepository.findByPhone(phone)
                    .orElseThrow(() -> BusinessException.invalid("ACCOUNT_RULE", "Nalog postoji ali nije pronađen."));
            if (!existing.getPhoneVerified()) {
                throw BusinessException.invalid("ACCOUNT_RULE", "Nalog sa ovim brojem već postoji, ali nije potvrđen. Postavite lozinku preko opcije „Zaboravljena lozinka“.");
            } else {
                throw BusinessException.invalid("ACCOUNT_RULE", "Broj telefona već postoji. Prijavite se.");
            }
        }

        if (email != null && !email.isBlank() && patientRepository.existsByEmail(email)) {
            throw BusinessException.invalid("ACCOUNT_RULE", "Email već postoji.");
        }

        String phoneCode = String.format("%06d", new Random().nextInt(999999));

        Patient patient = Patient.builder()
                .phone(phone)
                .password(passwordEncoder.encode(rawPassword))
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .dateOfBirth(dateOfBirth)
                .notes(notes)
                .active(false)
                .deleted(false)
                .emailVerified(true)   // ✅ automatically verified, we don't use email verification
                .phoneVerified(false)
                .verificationToken(null) // not used
                .phoneVerificationCode(phoneCode)
                .phoneVerificationCodeExpiry(LocalDateTime.now().plusMinutes(10))
                .build();

        patient = patientRepository.save(patient);

        // Print code to logs (since no real SMS yet)
        System.out.println("===== VERIFICATION CODE =====");
        System.out.println("Phone: " + phone + "  Code: " + phoneCode);
        System.out.println("=============================");

        return patient;
    }

    @Transactional
    public boolean verifyPhone(String phone, String code) {
        Optional<Patient> optPatient = patientRepository.findByPhone(phone);
        if (optPatient.isEmpty()) return false;
        Patient patient = optPatient.get();
        if (patient.getPhoneVerificationCode() != null &&
                patient.getPhoneVerificationCode().equals(code) &&
                patient.getPhoneVerificationCodeExpiry().isAfter(LocalDateTime.now())) {
            patient.setPhoneVerified(true);
            patient.setPhoneVerificationCode(null);
            patient.setPhoneVerificationCodeExpiry(null);
            patient.setActive(true);
            patientRepository.save(patient);
            return true;
        }
        return false;
    }

    @Transactional
    public void resendPhoneVerificationCode(String phone) {
        Patient patient = patientRepository.findByPhone(phone)
                .orElseThrow(() -> BusinessException.invalid("ACCOUNT_RULE", "Nalog sa tim brojem ne postoji."));
        if (patient.getPhoneVerified()) {
            throw BusinessException.invalid("ACCOUNT_RULE", "Telefon je već verifikovan.");
        }
        String newCode = String.format("%06d", new Random().nextInt(999999));
        patient.setPhoneVerificationCode(newCode);
        patient.setPhoneVerificationCodeExpiry(LocalDateTime.now().plusMinutes(5));
        patientRepository.save(patient);
        System.out.println("New phone code for " + phone + ": " + newCode);
    }

    public Patient findByEmail(String email) {
        return patientRepository.findByEmail(email)
                .orElseThrow(() -> BusinessException.invalid("ACCOUNT_RULE", "Nalog sa tim email‑om ne postoji."));
    }

    public Patient updatePatient(Patient patient) {
        return patientRepository.save(patient);
    }

    /** Serialises bookings of one patient until the caller's transaction ends. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Patient lock(Long id) {
        return patientRepository.findAndLockById(id)
                .orElseThrow(() -> BusinessException.notFound("PATIENT_NOT_FOUND", "Pacijent nije pronađen."));
    }

    /**
     * A walk-in has no usable password and an unverified phone. To sign in, the patient sets a password with
     * "forgot password", which proves that the phone is theirs.
     */
    @Transactional
    public Patient findOrCreateWalkIn(String phone, String firstName, String lastName) {
        return patientRepository.findByPhone(phone).orElseGet(() -> patientRepository.save(Patient.builder()
                .phone(phone).firstName(firstName).lastName(lastName)
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .active(true).deleted(false).emailVerified(false).phoneVerified(false)
                .build()));
    }
}
