package com.dentalclinic.patient;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patients;

    @Transactional(readOnly = true)
    public Patient getById(Long id) {
        return patients.findById(id).orElseThrow(PatientService::notFound);
    }

    /** Serialises bookings of one patient until the caller's transaction ends. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Patient lock(Long id) {
        return patients.findAndLockById(id).orElseThrow(PatientService::notFound);
    }

    /**
     * A walk-in has no password. If the clinic has written down an email address, the patient can set one with
     * "forgot password", which proves that the address is theirs.
     *
     * @param email what the patient told the clinic, or null; ignored if the patient already has an account
     */
    @Transactional
    public Patient findOrCreateWalkIn(String phone, String firstName, String lastName, String email) {
        Optional<Patient> known = patients.findAndLockByPhone(phone);
        if (known.isPresent() && known.get().isVerified()) {
            return known.get();
        }
        Patient patient = known.orElseGet(Patient::new);
        if (known.isEmpty() || patient.isUnfinishedRegistration()) {
            // Anybody can type a number into the registration form. The clinic knows who it is talking to, so what
            // was typed there must not give access to the appointments made here.
            patient.setPhone(phone);
            patient.setFirstName(firstName);
            patient.setLastName(lastName);
            patient.setEmail(null);
            patient.setDateOfBirth(null);
            patient.setNotes(null);
            patient.setPassword("");
            patient.setVerificationCode(null);
            patient.setActive(true);
        }
        if (email != null && !email.isBlank()) {
            assignEmail(patient, email.strip());
        }
        return patients.save(patient);
    }

    /** An address belongs to one patient; an unfinished registration does not keep it from others. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void assignEmail(Patient patient, String email) {
        patients.findByEmailIgnoreCase(email).filter(other -> !other.getId().equals(patient.getId())).ifPresent(other -> {
            if (!other.isUnfinishedRegistration()) {
                throw BusinessException.conflict("EMAIL_TAKEN", "Email već koristi drugi nalog.");
            }
            other.setEmail(null);
            other.setVerificationCode(null);
            patients.flush(); // before the other row takes the address
        });
        patient.setEmail(email);
    }

    private static BusinessException notFound() {
        return BusinessException.notFound("PATIENT_NOT_FOUND", "Pacijent nije pronađen.");
    }
}
