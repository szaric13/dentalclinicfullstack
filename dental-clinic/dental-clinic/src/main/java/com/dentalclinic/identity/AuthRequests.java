package com.dentalclinic.identity;

import jakarta.validation.constraints.NotBlank;

/** Small request bodies of the authentication endpoints. */
final class AuthRequests {

    private AuthRequests() {
    }

    record PatientLogin(@NotBlank(message = "Broj telefona je obavezan") String phone,
                        @NotBlank(message = "Lozinka je obavezna") String password) {
    }

    record DoctorLogin(@NotBlank(message = "Email je obavezan") String email,
                       @NotBlank(message = "Lozinka je obavezna") String password) {
    }

    record Refresh(@NotBlank(message = "Nedostaje refreshToken") String refreshToken) {
    }

    record Phone(@NotBlank(message = "Broj telefona je obavezan") String phone) {
    }

    record PhoneCode(@NotBlank(message = "Broj telefona je obavezan") String phone,
                     @NotBlank(message = "Kod je obavezan") String code) {
    }

    record PhoneReset(@NotBlank(message = "Broj telefona je obavezan") String phone,
                      @NotBlank(message = "Kod je obavezan") String code,
                      @NotBlank(message = "Nova lozinka je obavezna") String newPassword) {
    }

    record EmailAddress(@NotBlank(message = "Email je obavezan") String email) {
    }

    record LinkReset(@NotBlank(message = "Token je obavezan") String token,
                     @NotBlank(message = "Nova lozinka je obavezna") String newPassword) {
    }

    record PasswordChange(@NotBlank(message = "Trenutna lozinka je obavezna") String currentPassword,
                          @NotBlank(message = "Nova lozinka je obavezna") String newPassword) {
    }
}
