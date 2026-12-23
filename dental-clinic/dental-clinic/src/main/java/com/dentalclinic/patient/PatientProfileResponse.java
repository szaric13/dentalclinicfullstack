package com.dentalclinic.patient;

import java.time.LocalDate;

record PatientProfileResponse(Long id, String firstName, String lastName, String phone, String email,
                              LocalDate dateOfBirth, String notes) {

    static PatientProfileResponse from(Patient p) {
        return new PatientProfileResponse(p.getId(), p.getFirstName(), p.getLastName(), p.getPhone(), p.getEmail(),
                p.getDateOfBirth(), p.getNotes());
    }
}
