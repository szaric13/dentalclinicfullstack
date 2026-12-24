package com.dentalclinic.patient;

/** Links sent to the previous address must stop working: it was mistyped or belongs to somebody else. */
public record PatientEmailChanged(Long patientId) {
}
