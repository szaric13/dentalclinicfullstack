package com.dentalclinic.patient;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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
     * A walk-in has no password and an unverified phone. To sign in, the patient sets a password with
     * "forgot password", which proves that the phone is theirs.
     */
    @Transactional
    public Patient findOrCreateWalkIn(String phone, String firstName, String lastName) {
        return patients.findByPhone(phone).orElseGet(() -> patients.save(Patient.builder()
                .phone(phone).firstName(firstName).lastName(lastName).password("")
                .active(true).deleted(false).emailVerified(false).phoneVerified(false)
                .build()));
    }

    private static BusinessException notFound() {
        return BusinessException.notFound("PATIENT_NOT_FOUND", "Pacijent nije pronađen.");
    }
}
