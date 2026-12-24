package com.dentalclinic.notification;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param website invisible to people; only programs that fill in every field send it */
record ContactRequest(
        @NotBlank(message = "Ime je obavezno") @Size(max = 120, message = "Ime je predugačko")
        @Pattern(regexp = "[^\\p{Cntrl}]*", message = "Ime nije validno") String name,
        @NotBlank(message = "Email je obavezan") @Email(message = "Email nije validan")
        @Size(max = 255, message = "Email je predugačak") String email,
        @Size(max = 30, message = "Telefon je predugačak") String phone,
        @NotBlank(message = "Poruka je obavezna")
        @Size(max = 2000, message = "Poruka može imati najviše 2000 karaktera") String message,
        @AssertTrue(message = "Saglasnost je obavezna") boolean consent,
        String website) {
}
