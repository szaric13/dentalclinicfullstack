package com.dentalclinic.scheduling;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

record AppointmentRequest(
        @NotNull(message = "Doktor je obavezan") Long doctorId,
        @NotNull(message = "Usluga je obavezna") Long serviceId,
        @NotNull(message = "Datum i vreme su obavezni") LocalDateTime startDateTime,
        @Size(max = 500, message = "Napomena može imati najviše 500 karaktera") String patientNotes) {
}
