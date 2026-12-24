package com.dentalclinic.identity;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

record RegistrationRequest(
        @NotNull(message = "Broj telefona je obavezan")
        @Pattern(regexp = "[0-9]{9,15}", message = "Broj telefona nije validan") String phone,
        @NotNull(message = "Lozinka je obavezna") String password,
        @NotBlank(message = "Ime je obavezno") @Size(max = 100, message = "Ime je predugačko") String firstName,
        @NotBlank(message = "Prezime je obavezno") @Size(max = 100, message = "Prezime je predugačko") String lastName,
        @NotBlank(message = "Email je obavezan") @Email(message = "Email nije validan")
        @Size(max = 255, message = "Email je predugačak") String email,
        @Past(message = "Datum rođenja mora biti u prošlosti") LocalDate dateOfBirth,
        @Size(max = 2000, message = "Napomena može imati najviše 2000 karaktera") String notes) {
}
