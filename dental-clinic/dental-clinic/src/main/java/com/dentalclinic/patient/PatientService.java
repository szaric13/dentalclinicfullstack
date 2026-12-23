package com.dentalclinic.patient;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patients;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public Patient getById(Long id) {
        return patients.findById(id).orElseThrow(PatientService::notFound);
    }

    /** Without registrations that nobody has finished: those are not patients yet. */
    @Transactional(readOnly = true)
    public List<Patient> getAll() {
        return patients.findByDeletedFalseOrderById().stream().filter(p -> !p.isUnfinishedRegistration()).toList();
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
        if (known.isPresent() && known.get().hasAccount()) {
            return known.get();
        }
        Patient patient = known.orElseGet(Patient::new);
        if (known.isEmpty() || patient.isUnfinishedRegistration()) {
            // Anybody can type a number into the registration form. The clinic knows who it is talking to, so what
            // was typed there must not give access to the appointments made here.
            patient.setPhone(phone);
            patient.setFirstName(firstName);
            patient.setLastName(lastName);
            replaceEmail(patient, null);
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

    /**
     * Corrects what the clinic knows about a patient. The phone number and email address of an account are how its
     * owner signs in and recovers the password, so changing them here would hand the account to somebody else.
     */
    @Transactional
    public Patient changeByClinic(Long id, String phone, String firstName, String lastName, String email) {
        Patient patient = patients.findAndLockById(id).filter(p -> !p.getDeleted()).orElseThrow(PatientService::notFound);
        String address = email == null || email.isBlank() ? null : email.strip();
        boolean samePhone = phone.equals(patient.getPhone());
        boolean sameEmail = address == null ? patient.getEmail() == null : address.equalsIgnoreCase(patient.getEmail());
        if (patient.isVerified() && !(samePhone && sameEmail)) {
            throw BusinessException.conflict("PATIENT_HAS_ACCOUNT",
                    "Pacijent ima nalog na sajtu, pa njegov telefon i email ne mogu da se menjaju ovde.");
        }
        if (!samePhone && patients.findByPhone(phone).isPresent()) {
            throw BusinessException.conflict("PHONE_TAKEN", "Taj broj telefona ima drugi pacijent.");
        }
        patient.setPhone(phone);
        patient.setFirstName(firstName.strip());
        patient.setLastName(lastName.strip());
        if (!sameEmail) {
            assignEmail(patient, address);
        }
        return patient;
    }

    /** An address belongs to one patient; an unfinished registration does not keep it from others. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void assignEmail(Patient patient, String email) {
        if (email != null) {
            takeFromOthers(patient, email);
        }
        replaceEmail(patient, email);
    }

    private void takeFromOthers(Patient patient, String email) {
        patients.findByEmailIgnoreCase(email).filter(other -> !other.getId().equals(patient.getId())).ifPresent(other -> {
            if (!other.isUnfinishedRegistration()) {
                throw BusinessException.conflict("EMAIL_TAKEN", "Email već koristi drugi nalog.");
            }
            replaceEmail(other, null);
            other.setVerificationCode(null);
            patients.flush(); // before the other row takes the address
        });
    }

    private void replaceEmail(Patient patient, String email) {
        boolean leavesAddress = patient.getEmail() != null && !patient.getEmail().equalsIgnoreCase(email);
        patient.setEmail(email);
        if (leavesAddress) {
            events.publishEvent(new PatientEmailChanged(patient.getId()));
        }
    }

    public static BusinessException notFound() {
        return BusinessException.notFound("PATIENT_NOT_FOUND", "Pacijent nije pronađen.");
    }
}
