package com.dentalclinic.scheduling;

import java.time.LocalDateTime;

/** Only ever sent to the patient or the doctor of the appointment. Times are clinic wall-clock time. */
record AppointmentResponse(Long id, Long doctorId, String doctorName, Long patientId, String patientName,
                           String patientPhone, Long serviceId, String serviceName, LocalDateTime start, LocalDateTime end, String status,
                           String patientNotes, String cancellationReason) {

    static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getDoctor().getId(), a.getDoctor().getFullName(),
                a.getPatient().getId(), a.getPatient().getFullName(), a.getPatient().getPhone(), a.getService().getId(),
                a.getService().getName(), a.getStartDateTime(), a.getEndDateTime(), a.getStatus().name(),
                a.getPatientNotes(), a.getCancellationReason());
    }
}
