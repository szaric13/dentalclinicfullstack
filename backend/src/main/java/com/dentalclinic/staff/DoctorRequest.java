package com.dentalclinic.staff;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param specialization comma-separated if there are several */
record DoctorRequest(
        @NotBlank(message = "Ime je obavezno") @Size(max = 100, message = "Ime je predugačko") String firstName,
        @NotBlank(message = "Prezime je obavezno") @Size(max = 100, message = "Prezime je predugačko") String lastName,
        @NotBlank(message = "Email je obavezan") @Email(message = "Email nije validan")
        @Size(max = 255, message = "Email je predugačak") String email,
        @NotBlank(message = "Specijalizacija je obavezna")
        @Size(max = 255, message = "Specijalizacija je predugačka") String specialization,
        @Size(max = 20, message = "Telefon je predugačak") String phone) {
}
