package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;

import java.time.LocalDate;

/**
 * What the clinic sees about a patient.
 *
 * @param notes      about their health, written by the patient when opening the account
 * @param hasAccount the patient signs in with the phone number and recovers the password by email, so the clinic
 *                   cannot change either
 */
record PatientResponse(Long id, String firstName, String lastName, String phone, String email,
                       LocalDate dateOfBirth, String notes, boolean hasAccount) {

    static PatientResponse from(Patient p) {
        return new PatientResponse(p.getId(), p.getFirstName(), p.getLastName(), p.getPhone(), p.getEmail(),
                p.getDateOfBirth(), p.getNotes(), p.isVerified());
    }
}
