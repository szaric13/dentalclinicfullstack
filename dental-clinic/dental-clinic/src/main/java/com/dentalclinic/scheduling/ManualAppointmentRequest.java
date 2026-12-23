package com.dentalclinic.scheduling;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

record ManualAppointmentRequest(
        @NotNull(message = "Usluga je obavezna") Long serviceId,
        @NotNull(message = "Datum i vreme su obavezni") LocalDateTime startDateTime,
        @NotNull(message = "Broj telefona je obavezan")
        @Pattern(regexp = "[0-9]{9,15}", message = "Broj telefona nije validan") String patientPhone,
        @NotBlank(message = "Ime je obavezno") @Size(max = 100, message = "Ime je predugačko") String patientFirstName,
        @NotBlank(message = "Prezime je obavezno") @Size(max = 100, message = "Prezime je predugačko") String patientLastName,
        @Email(message = "Email nije validan") @Size(max = 255, message = "Email je predugačak") String patientEmail,
        @Size(max = 500, message = "Napomena može imati najviše 500 karaktera") String patientNotes) {
}
