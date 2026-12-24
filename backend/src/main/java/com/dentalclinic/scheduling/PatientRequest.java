package com.dentalclinic.scheduling;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record PatientRequest(
        @NotBlank(message = "Ime je obavezno") @Size(max = 100, message = "Ime je predugačko") String firstName,
        @NotBlank(message = "Prezime je obavezno") @Size(max = 100, message = "Prezime je predugačko") String lastName,
        @NotNull(message = "Broj telefona je obavezan")
        @Pattern(regexp = "[0-9]{9,15}", message = "Broj telefona nije validan") String phone,
        @Email(message = "Email nije validan") @Size(max = 255, message = "Email je predugačak") String email) {
}
